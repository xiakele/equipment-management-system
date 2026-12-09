package equipmentdesk.domain;

public class Staff extends Admin {
    public Staff(String netId, String name) {
        super(netId, name);
    }

    @Override
    public boolean hasPermission(Permission permission) {
        return true;
    }
}
