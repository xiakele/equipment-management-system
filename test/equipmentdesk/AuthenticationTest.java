package equipmentdesk;

import equipmentdesk.controller.AccountController;
import equipmentdesk.controller.AuthenticationController;
import equipmentdesk.controller.AuthenticationController.SetupResult;
import equipmentdesk.domain.Account;
import equipmentdesk.domain.AccountType;
import equipmentdesk.domain.Session;
import equipmentdesk.storage.AccountCreationResult;
import equipmentdesk.storage.AccountCreationResult.Status;
import equipmentdesk.storage.AppData;
import equipmentdesk.storage.DataStore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class AuthenticationTest {
    private static final String STAFF_PASSWORD = " staff passphrase 17 ";
    private static final String MEMBER_PASSWORD = "📷 equipment passphrase 17 ";

    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("equipmentdesk-auth-test-");
        try {
            Map<AccountType, String> codes = provisionAccounts(directory);
            redeemAndSignIn(directory, codes);
            verifyDeactivationAndMalformedData(directory);
            System.out.println("Authentication checks passed.");
        } finally {
            List<Path> paths;
            try (var entries = Files.walk(directory)) {
                paths = entries.sorted(Comparator.reverseOrder()).toList();
            }
            for (Path path : paths) {
                Files.delete(path);
            }
        }
    }

    private static Map<AccountType, String> provisionAccounts(Path directory) throws Exception {
        try (DataStore store = new DataStore(directory)) {
            AppData data = store.load();
            AuthenticationController auth = new AuthenticationController(data, store);
            AccountController accounts = new AccountController(data, store, auth);
            Path file = directory.resolve("accounts.properties");
            check(auth.needsInitialStaff(), "Fresh store needs initial Staff");
            check(auth.createInitialStaff("x@y", "Staff", STAFF_PASSWORD.toCharArray())
                    == SetupResult.INVALID_DETAILS, "Reject invalid NetID");
            check(auth.createInitialStaff("staff1", "Staff", "too short".toCharArray())
                    == SetupResult.INVALID_PASSWORD, "Reject short password");
            check(auth.createInitialStaff("staff1", "Staff", "🖥".repeat(129).toCharArray())
                    == SetupResult.INVALID_PASSWORD, "Reject long password");
            withBlockedSave(file, () -> {
                check(auth.createInitialStaff("staff1", "Staff", STAFF_PASSWORD.toCharArray())
                        == SetupResult.SAVE_FAILED, "First-run save failure is surfaced");
                check(auth.needsInitialStaff(), "Failed save leaves first-run setup available");
            });
            check(auth.createInitialStaff(" STAFF1 ", "First Staff", STAFF_PASSWORD.toCharArray())
                    == SetupResult.SUCCESS, "Initial Staff is saved");
            check(auth.createInitialStaff("staff2", "Other Staff", STAFF_PASSWORD.toCharArray())
                    == SetupResult.INVALID_SETUP, "First-run setup is consumed");
            check(auth.signIn("staff1", STAFF_PASSWORD.strip().toCharArray()) == null, "Password spaces matter");
            char[] password = STAFF_PASSWORD.toCharArray();
            Session staff = auth.signIn(" Staff1 ", password);
            check(staff != null && Arrays.equals(password, new char[password.length]),
                    "Staff signs in with a normalized NetID and the password buffer is cleared");
            check(!accounts.deactivateAccount(staff, staff.getAccount()), "Self-deactivation is forbidden");
            check(accounts.getAccounts(new Session(staff.getAccount())).isEmpty(), "Only the issued session is valid");
            withBlockedSave(file, () -> {
                AccountCreationResult failed = accounts.createAccount(staff, AccountType.STUDENT, "failed1", "Failed");
                check(failed.status() == Status.SAVE_FAILED && failed.setupCode() == null,
                        "A failed account save issues no code");
                check(data.findAccount("failed1") == null, "Failed save adds no account");
            });

            Map<AccountType, String> codes = new EnumMap<>(AccountType.class);
            for (AccountType type : AccountType.values()) {
                AccountCreationResult created = accounts.createAccount(staff, type, netId(type), "Equipment User");
                check(created.status() == Status.CREATED && created.setupCode().matches("[A-Za-z0-9_-]{22}"),
                        "Each role receives a URL-safe setup code");
                codes.put(type, created.setupCode());
                check(!Files.readString(file).contains(created.setupCode()), "The store contains only a code hash");
            }
            check(!Files.readString(file).contains(STAFF_PASSWORD), "The store contains only a password hash");
            check(accounts.createAccount(staff, AccountType.STAFF, " STAFF1 ", "Duplicate").status()
                    == Status.DUPLICATE_NET_ID, "Duplicate NetID is rejected");
            expectIOException(() -> {
                try (DataStore ignored = new DataStore(directory)) {
                    throw new AssertionError("A second store acquired the lock");
                }
            });
            return codes;
        }
    }

    private static void redeemAndSignIn(Path directory, Map<AccountType, String> codes) throws Exception {
        try (DataStore store = new DataStore(directory)) {
            AppData data = store.load();
            AuthenticationController auth = new AuthenticationController(data, store);
            AccountController accounts = new AccountController(data, store, auth);
            check(!auth.needsInitialStaff(), "An existing store opens at sign-in");
            Session staff = auth.signIn("staff1", STAFF_PASSWORD.toCharArray());
            check(staff != null, "Initial Staff credential survives restart");
            auth.signOut();
            check(accounts.getAccounts(staff).isEmpty(), "Sign-out invalidates the session");

            for (AccountType type : AccountType.values()) {
                String netId = netId(type);
                String code = codes.get(type);
                check(auth.signIn(netId, MEMBER_PASSWORD.toCharArray()) == null, "A pending account cannot sign in");
                String wrongCode = (code.startsWith("x") ? "X" : "x") + code.substring(1);
                check(auth.setUpPassword(netId, wrongCode.toCharArray(), MEMBER_PASSWORD.toCharArray())
                        == SetupResult.INVALID_SETUP, "Incorrect setup code is rejected");
                if (type == AccountType.STUDENT) {
                    withBlockedSave(directory.resolve("accounts.properties"), () ->
                            check(auth.setUpPassword(netId, code.toCharArray(), MEMBER_PASSWORD.toCharArray())
                                    == SetupResult.SAVE_FAILED, "Code remains usable after a failed save"));
                    redeemConcurrently(auth, netId, code);
                } else {
                    check(auth.setUpPassword(netId, code.toCharArray(), MEMBER_PASSWORD.toCharArray())
                            == SetupResult.SUCCESS, "A setup code survives restart and sets a password");
                }
                check(auth.setUpPassword(netId, code.toCharArray(), MEMBER_PASSWORD.toCharArray())
                        == SetupResult.INVALID_SETUP, "A redeemed setup code is rejected");

                Session user = auth.signIn(netId, MEMBER_PASSWORD.toCharArray());
                check(user != null && AccountType.of(user.getAccount()) == type, "The stored subtype signs in");
                if (type != AccountType.STAFF) {
                    check(accounts.getAccounts(user).isEmpty(), "Only Staff can list accounts");
                    check(accounts.createAccount(user, AccountType.STAFF, "unauthorized", "Unauthorized").status()
                            == Status.FORBIDDEN, "Only Staff can create accounts");
                    check(!accounts.deactivateAccount(user, staff.getAccount()), "Only Staff can deactivate accounts");
                }
                auth.signOut();
            }
            Session currentStaff = auth.signIn("staff1", STAFF_PASSWORD.toCharArray());
            Account student = data.findAccount(netId(AccountType.STUDENT));
            withBlockedSave(directory.resolve("accounts.properties"), () -> {
                check(!accounts.deactivateAccount(currentStaff, student), "Deactivation reports a failed save");
                check(student.isActive(), "Failed deactivation leaves the account active");
            });
            check(accounts.deactivateAccount(currentStaff, student) && data.findAccount(student.getNetId()) == student,
                    "Deactivation retains the original account object");
            check(accounts.createAccount(currentStaff, AccountType.STUDENT, student.getNetId(), "Duplicate").status()
                    == Status.DUPLICATE_NET_ID, "Inactive accounts retain their NetIDs");
        }
    }

    private static void verifyDeactivationAndMalformedData(Path directory) throws Exception {
        try (DataStore store = new DataStore(directory)) {
            AppData data = store.load();
            AuthenticationController auth = new AuthenticationController(data, store);
            String student = netId(AccountType.STUDENT);
            check(!data.findAccount(student).isActive() && auth.signIn(student, MEMBER_PASSWORD.toCharArray()) == null,
                    "A deactivated account stays inactive after restart");
            check(auth.signIn(netId(AccountType.TA), MEMBER_PASSWORD.toCharArray()) != null,
                    "A redeemed password survives restart");
        }
        Path file = directory.resolve("accounts.properties");
        String malformed = "version=123\naccount.count=1\n";
        Files.writeString(file, malformed);
        try (DataStore store = new DataStore(directory)) {
            expectIOException(store::load);
        }
        check(Files.readString(file).equals(malformed), "A malformed store is preserved");
    }

    private static void redeemConcurrently(AuthenticationController auth, String netId, String code) throws Exception {
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            Future<SetupResult> first = workers.submit(() ->
                    auth.setUpPassword(netId, code.toCharArray(), MEMBER_PASSWORD.toCharArray()));
            Future<SetupResult> second = workers.submit(() ->
                    auth.setUpPassword(netId, code.toCharArray(), MEMBER_PASSWORD.toCharArray()));
            List<SetupResult> results = List.of(first.get(), second.get());
            check(results.containsAll(List.of(SetupResult.SUCCESS, SetupResult.INVALID_SETUP)),
                    "Only one simultaneous redemption can succeed");
        } finally {
            workers.shutdownNow();
        }
    }

    private static void withBlockedSave(Path file, CheckedAction action) throws Exception {
        // A directory at the target path forces the atomic replacement itself to fail.
        Path backup = file.resolveSibling("accounts.original");
        boolean hasFile = Files.exists(file);
        if (hasFile) {
            Files.move(file, backup);
        }
        Files.createDirectory(file);
        try {
            action.run();
        } finally {
            Files.delete(file);
            if (hasFile) {
                Files.move(backup, file);
            }
        }
    }

    private static void expectIOException(CheckedAction action) throws Exception {
        try {
            action.run();
            throw new AssertionError("Expected an IOException");
        } catch (IOException expected) {
            // The caller verifies the state after the failure.
        }
    }

    private static String netId(AccountType type) {
        return "member" + type.ordinal();
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    @FunctionalInterface
    private interface CheckedAction {
        void run() throws Exception;
    }
}
