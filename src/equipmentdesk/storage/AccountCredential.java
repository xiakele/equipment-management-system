package equipmentdesk.storage;

public class AccountCredential {
    private String passwordHash;
    private String setupCodeHash;

    public AccountCredential(String setupCodeHash) {
        this.setupCodeHash = setupCodeHash;
    }

    public boolean verifyPassword(String password) {
        // TODO
        return false;
    }

    public boolean verifySetupCode(String code) {
        // TODO
        return false;
    }

    public void setPasswordAndConsumeCode(String password) {
        // TODO
    }
}
