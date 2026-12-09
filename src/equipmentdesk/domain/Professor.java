package equipmentdesk.domain;

public class Professor extends Borrower {
    public Professor(String netId, String name) {
        super(netId, name);
    }

    @Override
    public int getLoanDays() {
        return 14;
    }

    @Override
    public int getMaxItems() {
        return 5;
    }

    @Override
    public int getMaxExtensions() {
        return 2;
    }
}
