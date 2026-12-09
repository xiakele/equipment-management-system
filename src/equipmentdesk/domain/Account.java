package equipmentdesk.domain;

public abstract class Account {
    private final String netId;
    private final String name;
    private boolean active = true;

    protected Account(String netId, String name) {
        this.netId = netId;
        this.name = name;
    }

    public String getNetId() {
        return netId;
    }

    public String getName() {
        return name;
    }

    public boolean isActive() {
        return active;
    }

    public String getEmail() {
        return netId + "@nyu.edu";
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
