package equipmentdesk.domain;

public abstract class Admin extends Account {
    protected Admin(String netId, String name) {
        super(netId, name);
    }

    public abstract boolean hasPermission(Permission permission);
}
