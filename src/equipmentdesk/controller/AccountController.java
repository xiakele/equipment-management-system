package equipmentdesk.controller;

import equipmentdesk.domain.Account;
import equipmentdesk.domain.AccountType;
import equipmentdesk.storage.AccountCreationResult;
import equipmentdesk.storage.AppData;
import equipmentdesk.storage.DataStore;

import java.util.List;

public class AccountController {
    private final AppData appData;
    private final DataStore dataStore;

    public AccountController(AppData appData, DataStore dataStore) {
        this.appData = appData;
        this.dataStore = dataStore;
    }

    public List<Account> getAccounts() {
        // TODO
        return List.of();
    }

    public AccountCreationResult createAccount(AccountType type, String netId, String name) {
        // TODO
        return null;
    }

    public boolean deactivateAccount(Account account) {
        // TODO
        return false;
    }
}
