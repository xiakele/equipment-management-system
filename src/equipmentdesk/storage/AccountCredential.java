package equipmentdesk.storage;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

public final class AccountCredential {
    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";
    private static final int ITERATIONS = 600_000;
    private static final int SALT_BYTES = 16;
    private static final int HASH_BYTES = 32;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final boolean setupPending;
    private final byte[] salt;
    private final byte[] hash;

    private AccountCredential(boolean setupPending, byte[] salt, byte[] hash) {
        this.setupPending = setupPending;
        this.salt = salt;
        this.hash = hash;
    }

    public static AccountCredential forSetupCode(char[] code) {
        return create(true, code);
    }

    public static AccountCredential forPassword(char[] password) {
        // The new value holds only the password hash. A failed save leaves the old code usable.
        return create(false, password);
    }

    public boolean verifyPassword(char[] password) {
        return !setupPending && matches(password);
    }

    public boolean verifySetupCode(char[] code) {
        return setupPending && code != null && code.length == 22 && matches(code);
    }

    boolean hasPassword() {
        return !setupPending;
    }

    String encode() {
        Base64.Encoder encoder = Base64.getEncoder();
        String kind = setupPending ? "setup" : "password";
        return String.join("$", kind, ALGORITHM, Integer.toString(ITERATIONS),
                encoder.encodeToString(salt), encoder.encodeToString(hash));
    }

    static AccountCredential decode(String value) {
        String[] parts = value.split("\\$", -1);
        if (parts.length != 5 || !parts[1].equals(ALGORITHM) || !parts[2].equals(Integer.toString(ITERATIONS))) {
            throw new IllegalArgumentException("Invalid credential parameters");
        }
        boolean setupPending = switch (parts[0]) {
            case "setup" -> true;
            case "password" -> false;
            default -> throw new IllegalArgumentException("Invalid credential type");
        };
        Base64.Decoder decoder = Base64.getDecoder();
        byte[] salt = decoder.decode(parts[3]);
        byte[] hash = decoder.decode(parts[4]);
        if (salt.length != SALT_BYTES || hash.length != HASH_BYTES) {
            throw new IllegalArgumentException("Invalid credential hash or salt length");
        }
        return new AccountCredential(setupPending, salt, hash);
    }

    private static AccountCredential create(boolean setupPending, char[] secret) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        return new AccountCredential(setupPending, salt, derive(secret, salt));
    }

    private boolean matches(char[] secret) {
        byte[] derived = derive(secret, salt);
        try {
            return MessageDigest.isEqual(hash, derived);
        } finally {
            Arrays.fill(derived, (byte) 0);
        }
    }

    private static byte[] derive(char[] secret, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(secret, salt, ITERATIONS, HASH_BYTES * Byte.SIZE);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Credential hashing is unavailable", exception);
        } finally {
            spec.clearPassword();
        }
    }
}
