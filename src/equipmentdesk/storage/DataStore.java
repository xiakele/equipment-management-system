package equipmentdesk.storage;

import equipmentdesk.domain.Account;
import equipmentdesk.domain.AccountType;
import equipmentdesk.domain.Staff;

import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Properties;

public final class DataStore implements AutoCloseable {
    private static final String STORE_VERSION = "1";
    private static final int FIELDS_PER_ACCOUNT = 5;
    private static final System.Logger LOGGER = System.getLogger(DataStore.class.getName());

    private final Path accountsFile;
    private final Path inventoryFile;
    private final FileLock lock;

    public DataStore(Path directory) throws IOException {
        Files.createDirectories(directory);
        accountsFile = directory.resolve("accounts.properties");
        inventoryFile = directory.resolve("inventory.properties");
        // Keep the lock on a separate file so it survives each account store replacement.
        lock = lockDirectory(directory.resolve("accounts.lock"));
    }

    public AppData load() throws IOException {
        AppData appData = new AppData();
        loadAccounts(appData);
        try (InputStream input = Files.newInputStream(inventoryFile, LinkOption.NOFOLLOW_LINKS)) {
            Properties properties = new Properties();
            properties.load(input);
            InventorySnapshot.restore(appData, properties);
        } catch (NoSuchFileException exception) {
            // Existing account-only installations start with an empty catalog.
        } catch (IllegalArgumentException | IllegalStateException exception) {
            throw new IOException("The inventory store is malformed or has an unsupported version.", exception);
        }
        return appData;
    }

    private void loadAccounts(AppData appData) throws IOException {
        try {
            if (!Files.readAttributes(accountsFile, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS)
                    .isRegularFile()) {
                throw new IOException("The account store must be a regular file.");
            }
        } catch (NoSuchFileException exception) {
            return;
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(accountsFile, LinkOption.NOFOLLOW_LINKS)) {
            properties.load(input);
            if (!STORE_VERSION.equals(properties.getProperty("version"))) {
                throw new IllegalArgumentException("Unsupported account store version");
            }
            int count = Integer.parseInt(properties.getProperty("account.count"));
            if (count < 1 || properties.size() != 2L + (long) count * FIELDS_PER_ACCOUNT) {
                throw new IllegalArgumentException("Invalid account count");
            }
            boolean hasActiveStaffLogin = false;
            for (int index = 0; index < count; index++) {
                String prefix = accountPrefix(index);
                String netId = required(properties, prefix + "netId");
                if (!netId.equals(Account.normalizeNetId(netId)) || appData.findAccount(netId) != null) {
                    throw new IllegalArgumentException("Invalid or duplicate NetID");
                }
                AccountType type = AccountType.valueOf(required(properties, prefix + "type"));
                Account account = type.createAccount(netId, required(properties, prefix + "name"));
                boolean active = switch (required(properties, prefix + "active")) {
                    case "true" -> true;
                    case "false" -> false;
                    default -> throw new IllegalArgumentException("Invalid account status");
                };
                AccountCredential credential = AccountCredential.decode(required(properties, prefix + "credential"));
                account.setActive(active);
                appData.addAccount(account);
                appData.setCredential(netId, credential);
                hasActiveStaffLogin |= account instanceof Staff && active && credential.hasPassword();
            }
            if (!hasActiveStaffLogin) {
                throw new IllegalArgumentException("Missing active Staff login");
            }
        } catch (IllegalArgumentException exception) {
            throw new IOException("The account store is malformed or has an unsupported version.", exception);
        }
    }

    public boolean saveAccountChange(AppData appData, Account account, AccountCredential credential, boolean active) {
        if (!lock.isValid()) {
            return false;
        }
        Properties properties = new Properties();
        int count = 0;
        boolean existingAccount = false;
        // The caller holds the AppData lock. Stage one change without mutating any live account objects.
        for (Account current : appData.getAccounts()) {
            if (current == account) {
                putAccount(properties, count++, account, credential, active);
                existingAccount = true;
            } else {
                putAccount(properties, count++, current, appData.findCredential(current.getNetId()), current.isActive());
            }
        }
        if (!existingAccount) {
            putAccount(properties, count++, account, credential, active);
        }
        properties.setProperty("version", STORE_VERSION);
        properties.setProperty("account.count", Integer.toString(count));
        return write(accountsFile, properties);
    }

    public boolean saveInventory(InventorySnapshot snapshot) {
        return lock.isValid() && write(inventoryFile, snapshot.encode());
    }

    @Override
    public void close() throws IOException {
        lock.channel().close();
    }

    private boolean write(Path file, Properties properties) {
        Path temporary = null;
        try {
            Path directory = file.getParent();
            String prefix = file.getFileName() + "-";
            if (Files.getFileStore(directory).supportsFileAttributeView("posix")) {
                temporary = Files.createTempFile(directory, prefix, ".tmp",
                        PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
            } else {
                temporary = Files.createTempFile(directory, prefix, ".tmp");
            }
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE)) {
                properties.store(Channels.newOutputStream(channel), "Equipment Desk " + file.getFileName());
                channel.force(true);
            }
            Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException | SecurityException exception) {
            if (temporary != null) {
                try {
                    Files.deleteIfExists(temporary);
                } catch (IOException | SecurityException cleanupFailure) {
                    exception.addSuppressed(cleanupFailure);
                }
            }
            LOGGER.log(System.Logger.Level.WARNING, "Could not save " + file.getFileName(), exception);
            return false;
        }
    }

    private static FileLock lockDirectory(Path path) throws IOException {
        FileChannel channel = FileChannel.open(path, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
                LinkOption.NOFOLLOW_LINKS);
        FileLock acquired = null;
        try {
            acquired = channel.tryLock();
            if (acquired == null) {
                throw new IOException("Another Equipment Desk instance is using the account store.");
            }
            return acquired;
        } catch (OverlappingFileLockException exception) {
            throw new IOException("Another Equipment Desk instance is using the account store.", exception);
        } finally {
            if (acquired == null) {
                channel.close();
            }
        }
    }

    private static void putAccount(Properties properties, int index, Account account, AccountCredential credential,
                                   boolean active) {
        String prefix = accountPrefix(index);
        properties.setProperty(prefix + "netId", account.getNetId());
        properties.setProperty(prefix + "name", account.getName());
        properties.setProperty(prefix + "type", AccountType.of(account).name());
        properties.setProperty(prefix + "active", Boolean.toString(active));
        properties.setProperty(prefix + "credential", credential.encode());
    }

    private static String accountPrefix(int index) {
        return "account." + index + ".";
    }

    private static String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing account property " + key);
        }
        return value;
    }
}
