package equipmentdesk.controller;

import equipmentdesk.domain.Session;
import equipmentdesk.storage.AppData;
import equipmentdesk.storage.DataStore;

public class AuthenticationController {
    private final AppData appData;
    private final DataStore dataStore;
    private Session session;

    public AuthenticationController(AppData appData, DataStore dataStore) {
        this.appData = appData;
        this.dataStore = dataStore;
    }

    public Session signIn(String netId, String password) {
        // TODO
        return null;
    }

    public boolean setUpPassword(String netId, String code, String password) {
        // TODO
        return false;
    }

    public void signOut() {
        session = null;
    }
}
