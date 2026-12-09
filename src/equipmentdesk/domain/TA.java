package equipmentdesk.domain;

public class TA extends Borrower {
    public TA(String netId, String name) {
        super(netId, name);
    }

    @Override
    public int getLoanDays() {
        return 7;
    }

    @Override
    public int getMaxItems() {
        return 3;
    }

    @Override
    public int getMaxExtensions() {
        return 1;
    }
}
