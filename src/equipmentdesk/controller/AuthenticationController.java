package equipmentdesk.controller;

import equipmentdesk.domain.Account;
import equipmentdesk.domain.AccountType;
import equipmentdesk.domain.Session;
import equipmentdesk.storage.AccountCredential;
import equipmentdesk.storage.AppData;
import equipmentdesk.storage.DataStore;

import java.util.Arrays;

public class AuthenticationController {
    public enum SetupResult {
        SUCCESS, INVALID_SETUP, INVALID_DETAILS, INVALID_PASSWORD, SAVE_FAILED
    }

    public static final int MIN_PASSWORD_LENGTH = 15;
    public static final int MAX_PASSWORD_LENGTH = 128;

    private final AppData appData;
    private final DataStore dataStore;
    private Session session;

    public AuthenticationController(AppData appData, DataStore dataStore) {
        this.appData = appData;
        this.dataStore = dataStore;
    }

    public Session signIn(String netId, char[] password) {
        try {
            synchronized (appData) {
                String normalized = Account.normalizeNetId(netId);
                Account account = appData.findAccount(normalized);
                AccountCredential credential = appData.findCredential(normalized);
                if (session != null || account == null || !account.isActive() || credential == null
                        || !validPassword(password) || !credential.verifyPassword(password)) {
                    return null;
                }
                session = new Session(account);
                return session;
            }
        } finally {
            clear(password);
        }
    }

    public SetupResult setUpPassword(String netId, char[] code, char[] password) {
        try {
            if (!validPassword(password)) {
                return SetupResult.INVALID_PASSWORD;
            }
            // Use the same lock as account management so code redemption and deactivation cannot race.
            synchronized (appData) {
                String normalized = Account.normalizeNetId(netId);
                Account account = appData.findAccount(normalized);
                AccountCredential credential = appData.findCredential(normalized);
                if (account == null || !account.isActive() || credential == null || !credential.verifySetupCode(code)) {
                    return SetupResult.INVALID_SETUP;
                }
                AccountCredential newCredential = AccountCredential.forPassword(password);
                if (!dataStore.saveAccountChange(appData, account, newCredential, true)) {
                    return SetupResult.SAVE_FAILED;
                }
                appData.setCredential(normalized, newCredential);
                return SetupResult.SUCCESS;
            }
        } finally {
            clear(code);
            clear(password);
        }
    }

    public boolean needsInitialStaff() {
        synchronized (appData) {
            return appData.getAccounts().isEmpty();
        }
    }

    public SetupResult createInitialStaff(String netId, String name, char[] password) {
        try {
            String normalized = Account.normalizeNetId(netId);
            if (normalized == null || name == null || name.isBlank()) {
                return SetupResult.INVALID_DETAILS;
            }
            if (!validPassword(password)) {
                return SetupResult.INVALID_PASSWORD;
            }
            synchronized (appData) {
                if (!needsInitialStaff()) {
                    return SetupResult.INVALID_SETUP;
                }
                Account account = AccountType.STAFF.createAccount(normalized, name.strip());
                AccountCredential credential = AccountCredential.forPassword(password);
                if (!dataStore.saveAccountChange(appData, account, credential, true)) {
                    return SetupResult.SAVE_FAILED;
                }
                appData.addAccount(account);
                appData.setCredential(normalized, credential);
                return SetupResult.SUCCESS;
            }
        } finally {
            clear(password);
        }
    }

    public void signOut() {
        synchronized (appData) {
            session = null;
        }
    }

    boolean isCurrentSession(Session candidate) {
        synchronized (appData) {
            return candidate != null && candidate == session && candidate.getAccount().isActive();
        }
    }

    private static boolean validPassword(char[] password) {
        if (password == null || password.length > MAX_PASSWORD_LENGTH * 2) {
            return false;
        }
        int length = Character.codePointCount(password, 0, password.length);
        return length >= MIN_PASSWORD_LENGTH && length <= MAX_PASSWORD_LENGTH;
    }

    private static void clear(char[] secret) {
        if (secret != null) {
            Arrays.fill(secret, '\0');
        }
    }
}
