package equipmentdesk.domain;

public class Session {
    private final Account account;

    public Session(Account account) {
        this.account = account;
    }

    public Account getAccount() {
        return account;
    }
}
