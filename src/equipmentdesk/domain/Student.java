package equipmentdesk.domain;

public class Student extends Borrower {
    public Student(String netId, String name) {
        super(netId, name);
    }

    @Override
    public int getLoanDays() {
        return 7;
    }

    @Override
    public int getMaxItems() {
        return 2;
    }

    @Override
    public int getMaxExtensions() {
        return 1;
    }
}
