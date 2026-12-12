package equipmentdesk.controller;

import equipmentdesk.domain.Account;
import equipmentdesk.domain.AccountType;
import equipmentdesk.domain.Admin;
import equipmentdesk.domain.Permission;
import equipmentdesk.domain.Session;
import equipmentdesk.storage.AccountCreationResult;
import equipmentdesk.storage.AccountCreationResult.Status;
import equipmentdesk.storage.AccountCredential;
import equipmentdesk.storage.AppData;
import equipmentdesk.storage.DataStore;

import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

public class AccountController {
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AppData appData;
    private final DataStore dataStore;
    private final AuthenticationController authenticationController;

    public AccountController(AppData appData, DataStore dataStore, AuthenticationController authenticationController) {
        this.appData = appData;
        this.dataStore = dataStore;
        this.authenticationController = authenticationController;
    }

    public List<Account> getAccounts(Session session) {
        synchronized (appData) {
            return canManageAccounts(session) ? appData.getAccounts() : List.of();
        }
    }

    public AccountCreationResult createAccount(Session session, AccountType type, String netId, String name) {
        synchronized (appData) {
            if (!canManageAccounts(session)) {
                return new AccountCreationResult(Status.FORBIDDEN, null);
            }
            String normalized = Account.normalizeNetId(netId);
            if (type == null || normalized == null || name == null || name.isBlank()) {
                return new AccountCreationResult(Status.INVALID_DETAILS, null);
            }
            if (appData.findAccount(normalized) != null) {
                return new AccountCreationResult(Status.DUPLICATE_NET_ID, null);
            }

            Account account = type.createAccount(normalized, name.strip());
            byte[] randomBytes = new byte[16];
            RANDOM.nextBytes(randomBytes);
            String setupCode = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
            Arrays.fill(randomBytes, (byte) 0);
            char[] code = setupCode.toCharArray();
            try {
                AccountCredential credential = AccountCredential.forSetupCode(code);
                if (!dataStore.saveAccountChange(appData, account, credential, true)) {
                    return new AccountCreationResult(Status.SAVE_FAILED, null);
                }
                appData.addAccount(account);
                appData.setCredential(normalized, credential);
                return new AccountCreationResult(Status.CREATED, setupCode);
            } finally {
                Arrays.fill(code, '\0');
            }
        }
    }

    public boolean deactivateAccount(Session session, Account account) {
        synchronized (appData) {
            if (!canManageAccounts(session) || account == null || account == session.getAccount()
                    || !account.isActive() || appData.findAccount(account.getNetId()) != account) {
                return false;
            }
            AccountCredential credential = appData.findCredential(account.getNetId());
            if (!dataStore.saveAccountChange(appData, account, credential, false)) {
                return false;
            }
            // Keep the original account object referenced by any existing loan or request.
            account.setActive(false);
            return true;
        }
    }

    private boolean canManageAccounts(Session session) {
        return authenticationController.isCurrentSession(session) && session.getAccount() instanceof Admin admin
                && admin.hasPermission(Permission.MANAGE_ACCOUNTS);
    }
}
