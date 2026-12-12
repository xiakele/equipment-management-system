package equipmentdesk;

import equipmentdesk.controller.AccountController;
import equipmentdesk.controller.AuthenticationController;
import equipmentdesk.controller.AuthenticationController.SetupResult;
import equipmentdesk.controller.ItemController;
import equipmentdesk.domain.Accessory;
import equipmentdesk.domain.AccountType;
import equipmentdesk.domain.Device;
import equipmentdesk.domain.EquipmentModel;
import equipmentdesk.domain.ItemStatus;
import equipmentdesk.domain.ItemType;
import equipmentdesk.domain.Session;
import equipmentdesk.storage.AppData;
import equipmentdesk.storage.DataStore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Set;

public final class InventoryTest {
    private static final String PASSWORD = "Temporary test password";
    private final AppData data;
    private final AuthenticationController auth;
    private final AccountController accounts;
    private final ItemController items;

    private InventoryTest(DataStore store) throws IOException {
        data = store.load();
        auth = new AuthenticationController(data, store);
        accounts = new AccountController(data, store, auth);
        items = new ItemController(data, store, auth);
    }

    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("equipmentdesk-inventory-");
        Path file = directory.resolve("inventory.properties");
        try {
            try (DataStore store = new DataStore(directory)) {
                new InventoryTest(store).createInventory(file);
            }
            try (DataStore store = new DataStore(directory)) {
                new InventoryTest(store).verifyInventory();
            }
            Files.writeString(file, "version=1\nmodel.count=4\n");
            try (DataStore store = new DataStore(directory)) {
                store.load();
                throw new AssertionError("Corrupt inventory should not load");
            } catch (IOException expected) {
                check(Files.readString(file).contains("model.count=4"), "Invalid file preserved");
            }
            System.out.println("Inventory checks passed.");
        } finally {
            try (var paths = Files.walk(directory)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
    }

    private Session login(String id) {
        auth.signOut();
        Session session = auth.signIn(id, PASSWORD.toCharArray());
        check(session != null, "Sign in " + id);
        return session;
    }

    private void createAccount(Session staff, AccountType role, String id) {
        String code = accounts.createAccount(staff, role, id, id).setupCode();
        check(auth.setUpPassword(id, code.toCharArray(), PASSWORD.toCharArray()) == SetupResult.SUCCESS, "Setup " + id);
    }

    private void createInventory(Path file) throws Exception {
        check(auth.createInitialStaff("staff", "Staff", PASSWORD.toCharArray()) == SetupResult.SUCCESS, "Setup Staff");
        Session staff = login("staff");
        createAccount(staff, AccountType.STUDENT, "student");
        createAccount(staff, AccountType.STUDENT_WORKER, "worker");
        check(!items.addEquipmentModel(new Session(staff.getAccount()), ItemType.DEVICE, "Camera", "Photo"),
                "Forged session rejected");
        check(items.addEquipmentModel(staff, ItemType.DEVICE, " Camera ", "Photo"), "Add camera model");
        check(!items.addEquipmentModel(staff, ItemType.DEVICE, "CAMERA", "Photo"), "Reject duplicate names");
        check(items.addEquipmentModel(staff, ItemType.ACCESSORY, "Battery", "Power"), "Add accessory model");
        check(items.searchEquipment(staff, "").size() == 2, "Zero stock models remain visible");
        EquipmentModel camera = items.searchEquipment(staff, "amE").get(0).model();
        EquipmentModel battery = items.searchEquipment(staff, "bat").get(0).model();
        check(!items.registerUnit(staff, new EquipmentModel("Camera", ItemType.DEVICE, "Photo"), "C1"),
                "Reject unregistered model");
        check(items.registerUnit(staff, camera, " C1 ") && items.registerUnit(staff, camera, "C2"), "Add cameras");
        check(!items.registerUnit(staff, battery, "c1"), "Asset IDs are unique across models");
        check(items.registerUnit(staff, battery, "B1"), "Register accessory");
        Device first = (Device) data.findItemByAssetId("C1");
        Device second = (Device) data.findItemByAssetId("C2");
        Accessory pack = (Accessory) data.findItemByAssetId("B1");
        check(items.setDeviceAccessories(staff, first, Set.of(pack)), "Bind battery");
        check(!items.setDeviceAccessories(staff, second, Set.of(pack)), "Cannot share a fixed accessory");
        check(!items.setDeviceAccessories(staff, first, Set.of(new Accessory("B1", battery))), "Reject foreign unit");
        check(items.getAvailability(staff, battery).availableCount() == 0, "Fixed accessory excluded from stock");
        check(items.setDeviceAccessories(staff, first, Set.of()), "Remove battery");
        check(items.getAvailability(staff, battery).availableCount() == 1, "Unbound stock restored");
        check(items.setDeviceAccessories(staff, first, Set.of(pack)), "Restore bundle");
        check(!items.updateStatus(staff, second, ItemStatus.RESERVED)
                && !items.updateStatus(staff, second, ItemStatus.CHECKED_OUT), "No manual lending states");
        check(items.updateStatus(staff, second, ItemStatus.RETIRED), "Retire second camera");
        blockSave(file, () -> {
            check(!items.updateStatus(staff, first, ItemStatus.DAMAGED), "Status save failed");
            check(first.getStatus() == ItemStatus.AVAILABLE, "No partial status update");
            check(!items.setDeviceAccessories(staff, first, Set.of()), "Bundle save failed");
            check(first.getAccessories().contains(pack), "No partial bundle edit");
        });
        Session worker = login("worker");
        check(items.getInventory(staff).isEmpty() && items.getInventory(worker).isEmpty(), "No stale or worker access");
        check(!items.registerUnit(worker, camera, "C3"), "Worker cannot change inventory");
    }

    private void verifyInventory() {
        Session student = login("student");
        Device camera = (Device) data.findItemByAssetId("C1");
        check(camera.getAccessories().contains(data.findItemByAssetId("B1")), "Shared accessory after restart");
        check(items.getAvailability(student, camera.getModel()).availableCount() == 1, "Retirement persisted");
        check(items.searchEquipment(student, "BATTERY").get(0).availableCount() == 0, "Bundle persisted");
        check(items.getInventory(student).isEmpty(), "Borrower cannot read raw inventory");
        check(!items.updateStatus(student, camera, ItemStatus.DAMAGED), "Borrower cannot change inventory");
        check(items.getInventory(login("staff")).size() == 3, "Staff inventory after restart");
    }

    private static void blockSave(Path file, Runnable action) throws IOException {
        Path backup = file.resolveSibling("inventory.original");
        Files.move(file, backup);
        Files.createDirectory(file);
        try {
            action.run();
        } finally {
            Files.delete(file);
            Files.move(backup, file);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
