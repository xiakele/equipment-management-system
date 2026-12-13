package equipmentdesk;

import equipmentdesk.controller.AccountController;
import equipmentdesk.controller.AuthenticationController;
import equipmentdesk.controller.AuthenticationController.SetupResult;
import equipmentdesk.controller.ItemController;
import equipmentdesk.controller.RequestController;
import equipmentdesk.domain.Accessory;
import equipmentdesk.domain.AccountType;
import equipmentdesk.domain.CheckoutRequest;
import equipmentdesk.domain.Device;
import equipmentdesk.domain.EquipmentModel;
import equipmentdesk.domain.ItemStatus;
import equipmentdesk.domain.ItemType;
import equipmentdesk.domain.Loan;
import equipmentdesk.domain.RequestStatus;
import equipmentdesk.domain.Session;
import equipmentdesk.storage.AppData;
import equipmentdesk.storage.DataStore;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

public final class InventoryTest {
    private static final String PASSWORD = "Temporary test password";
    private final AppData data;
    private final AuthenticationController auth;
    private final AccountController accounts;
    private final ItemController items;
    private final RequestController requests;

    private InventoryTest(DataStore store) throws IOException {
        data = store.load();
        auth = new AuthenticationController(data, store);
        accounts = new AccountController(data, store, auth);
        items = new ItemController(data, store, auth);
        requests = new RequestController(data, store, auth);
    }

    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("equipmentdesk-inventory-");
        Path file = directory.resolve("inventory.properties");
        try {
            try (DataStore store = new DataStore(directory)) {
                new InventoryTest(store).createInventory(file);
            }
            try (DataStore store = new DataStore(directory)) {
                InventoryTest test = new InventoryTest(store);
                test.verifyInventory();
                test.submitAndReview(file);
            }
            try (DataStore store = new DataStore(directory)) {
                new InventoryTest(store).verifyRequests();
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
        createAccount(staff, AccountType.TA, "ta");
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

    private void submitAndReview(Path file) throws Exception {
        Session student = login("student");
        Device camera = (Device) data.findItemByAssetId("C1");
        EquipmentModel model = camera.getModel();
        check(requests.submitRequest(student, data.findItemByAssetId("B1").getModel()) == null,
                "A bundled battery cannot be requested separately");
        check(requests.submitRequest(new Session(student.getAccount()), model) == null, "Reject forged borrower");
        blockSave(file, () -> {
            check(requests.submitRequest(student, model) == null, "Submission reports write failure");
            check(camera.getStatus() == ItemStatus.AVAILABLE && requests.getRequestsByBorrower(student).isEmpty(),
                    "Failed reservation leaves both objects unchanged");
        });

        var workers = Executors.newFixedThreadPool(2);
        try {
            CountDownLatch start = new CountDownLatch(1);
            var first = workers.submit(() -> {
                start.await();
                return requests.submitRequest(student, model);
            });
            var second = workers.submit(() -> {
                start.await();
                return requests.submitRequest(student, model);
            });
            start.countDown();
            check((first.get() == null) != (second.get() == null), "Only one submission can claim the last camera");
        } finally {
            workers.shutdownNow();
        }
        CheckoutRequest pending = requests.getRequestsByBorrower(student).get(0);
        check(requests.getBorrowingSlots(student) == 1 && pending.getAssignedUnit() == camera
                && camera.getStatus() == ItemStatus.RESERVED, "Reservation consumes a slot");
        check(requests.getOpenRequests(student).isEmpty() && !requests.reviewRequest(student, pending, true),
                "Borrower cannot access the counter");
        Session worker = login("worker");
        check(requests.getRequestsByBorrower(student).isEmpty(), "Stale borrower session rejected");
        check(requests.getOpenRequests(worker).equals(List.of(pending)), "Worker can see pending requests");
        CheckoutRequest fake = new CheckoutRequest(pending.getRequestId(), pending.getBorrower(), model, camera,
                pending.getSubmittedOn());
        check(!requests.reviewRequest(worker, fake, true), "Cannot review a detached copy");
        blockSave(file, () -> {
            check(!requests.reviewRequest(worker, pending, false), "Review reports write failure");
            check(pending.getStatus() == RequestStatus.PENDING && camera.getStatus() == ItemStatus.RESERVED,
                    "Failed rejection preserves the reservation");
        });
        check(requests.reviewRequest(worker, pending, false), "Worker rejects pending request");
        check(camera.getStatus() == ItemStatus.AVAILABLE && data.countBorrowingSlots(pending.getBorrower()) == 0,
                "Rejection releases unit and slot");
        check(requests.getOpenRequests(worker).isEmpty(), "Rejected request left queue");
        Session borrower = login("student");
        check(requests.submitRequest(borrower, model) != null, "Request released unit again");
        CheckoutRequest retry = requests.getRequestsByBorrower(borrower).get(1);
        Session staff = login("staff");
        check(!items.updateStatus(staff, camera, ItemStatus.MISSING)
                && !items.setDeviceAccessories(staff, camera, Set.of()), "Reservation protects unit and bundle");
        check(requests.reviewRequest(staff, retry, true), "Staff approves");
        check(!requests.reviewRequest(staff, retry, false) && camera.getStatus() == ItemStatus.RESERVED,
                "Approved request keeps its unit and cannot be rejected");
        check(items.registerUnit(staff, model, "C3") && items.registerUnit(staff, model, "C4"),
                "Add stock while reservation exists");
        Session again = login("student");
        check(requests.submitRequest(again, model) != null && requests.getBorrowingSlots(again) == 2,
                "Approved and pending requests use two slots");
        check(requests.submitRequest(again, model) == null && items.getAvailability(again, model).availableCount() == 1,
                "Student limit applies despite remaining stock");
    }

    private void verifyRequests() {
        Session staff = login("staff");
        List<CheckoutRequest> queue = requests.getOpenRequests(staff);
        check(queue.size() == 2 && queue.get(0).getStatus() == RequestStatus.PENDING
                && queue.get(1).getStatus() == RequestStatus.APPROVED, "Pending and approved survive restart");
        Device camera = (Device) data.findItemByAssetId("C1");
        CheckoutRequest approved = queue.get(1);
        check(approved.getAssignedUnit() == camera && approved.getModel() == camera.getModel()
                && camera.getAccessories().contains(data.findItemByAssetId("B1")), "Reserved kit keeps object identity");
        Session student = login("student");
        List<CheckoutRequest> history = requests.getRequestsByBorrower(student);
        check(history.size() == 3 && history.get(0).getStatus() == RequestStatus.REJECTED
                && requests.getBorrowingSlots(student) == 2, "Borrower history and quota survive restart");
        Session ta = login("ta");
        check(requests.getRequestsByBorrower(ta).isEmpty(), "Borrowers only see their own requests");
        String id = requests.submitRequest(ta, camera.getModel());
        check(id != null && history.stream().noneMatch(r -> r.getRequestId().equals(id)), "Unique ID after restart");

        // Build an unsaved loan by hand to check slot counting at each loan status; LoanTest covers the real flow.
        camera.setStatus(ItemStatus.CHECKED_OUT);
        data.findItemByAssetId("B1").setStatus(ItemStatus.CHECKED_OUT);
        approved.markFulfilled();
        Loan loan = new Loan("L1", approved, LocalDate.now(), LocalDate.now().plusDays(7));
        loan.addItem(camera);
        loan.addItem(data.findItemByAssetId("B1"));
        data.addLoan(loan);
        check(data.countBorrowingSlots(approved.getBorrower()) == 2, "One loan replaces one request for a kit");
        loan.markExtensionPending();
        check(data.countBorrowingSlots(approved.getBorrower()) == 2, "Pending extension still counts");
        loan.extend(7);
        loan.markReturnPending();
        check(data.countBorrowingSlots(approved.getBorrower()) == 2, "Pending return still counts");
        loan.close(LocalDate.now());
        loan.getItems().forEach(item -> item.setStatus(ItemStatus.AVAILABLE));
        check(data.countBorrowingSlots(approved.getBorrower()) == 1, "Closed loan releases the slot");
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
