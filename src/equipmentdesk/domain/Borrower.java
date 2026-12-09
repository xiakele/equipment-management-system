package equipmentdesk.domain;

public abstract class Borrower extends Account {
    protected Borrower(String netId, String name) {
        super(netId, name);
    }

    public abstract int getLoanDays();

    public abstract int getMaxItems();

    public abstract int getMaxExtensions();
}
