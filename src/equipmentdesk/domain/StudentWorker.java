package equipmentdesk.domain;

public class StudentWorker extends Admin {
    public StudentWorker(String netId, String name) {
        super(netId, name);
    }

    @Override
    public boolean hasPermission(Permission permission) {
        return false;
    }
}
