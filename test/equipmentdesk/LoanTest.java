package equipmentdesk;

import equipmentdesk.controller.AccountController;
import equipmentdesk.controller.AuthenticationController;
import equipmentdesk.controller.AuthenticationController.SetupResult;
import equipmentdesk.controller.ItemController;
import equipmentdesk.controller.LoanController;
import equipmentdesk.controller.RequestController;
import equipmentdesk.domain.Accessory;
import equipmentdesk.domain.AccountType;
import equipmentdesk.domain.CheckoutRequest;
import equipmentdesk.domain.Device;
import equipmentdesk.domain.EquipmentModel;
import equipmentdesk.domain.InspectionDisposition;
import equipmentdesk.domain.ItemStatus;
import equipmentdesk.domain.ItemType;
import equipmentdesk.domain.Loan;
import equipmentdesk.domain.LoanStatus;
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
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

public final class LoanTest {
    private static final String PASSWORD = "Temporary test password";
    private static final InspectionDisposition OK = InspectionDisposition.AVAILABLE;
    private final AppData data;
    private final AuthenticationController auth;
    private final AccountController accounts;
    private final ItemController items;
    private final RequestController requests;
    private final LoanController loans;

    private LoanTest(DataStore store) throws IOException {
        data = store.load();
        auth = new AuthenticationController(data, store);
        accounts = new AccountController(data, store, auth);
        items = new ItemController(data, store, auth);
        requests = new RequestController(data, store, auth);
        loans = new LoanController(data, store, auth);
    }

    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("equipmentdesk-loans-");
        Path file = directory.resolve("inventory.properties");
        try {
            try (DataStore store = new DataStore(directory)) {
                LoanTest test = new LoanTest(store);
                test.createKit();
                test.checkOutKit(file);
                test.requestExtension(file);
            }
            String pending = Files.readString(file);
            rejectTampered(directory, file, pending.replace("loan.count=1", "loan.count=0"));
            rejectTampered(directory, file, pending.replace("loan.0.status=EXTENSION_PENDING", "loan.0.status=CLOSED"));
            rejectTampered(directory, file, pending.replace("loan.0.item.1=B1", "loan.0.item.1=B2"));
            try (DataStore store = new DataStore(directory)) {
                new LoanTest(store).approveExtension(file);
            }
            try (DataStore store = new DataStore(directory)) {
                new LoanTest(store).checkIn();
            }
            try (DataStore store = new DataStore(directory)) {
                new LoanTest(store).refuseExtension();
            }
            try (DataStore store = new DataStore(directory)) {
                new LoanTest(store).verifyHistory();
            }
            System.out.println("Loan checks passed.");
        } finally {
            try (var paths = Files.walk(directory)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(path);
                }
            }
        }
    }

    private void createKit() {
        check(auth.createInitialStaff("staff", "Staff", PASSWORD.toCharArray()) == SetupResult.SUCCESS, "Setup Staff");
        Session staff = login("staff");
        createAccount(staff, AccountType.STUDENT, "student");
        createAccount(staff, AccountType.STUDENT_WORKER, "worker");
        createAccount(staff, AccountType.TA, "ta");
        check(items.addEquipmentModel(staff, ItemType.DEVICE, "Camera", "Photo")
                && items.addEquipmentModel(staff, ItemType.ACCESSORY, "Battery", "Power"), "Add models");
        EquipmentModel camera = items.searchEquipment(staff, "camera").get(0).model();
        EquipmentModel battery = items.searchEquipment(staff, "battery").get(0).model();
        check(items.registerUnit(staff, camera, "C1") && items.registerUnit(staff, battery, "B1")
                && items.registerUnit(staff, battery, "B2"), "Register units");
        check(items.setDeviceAccessories(staff, device(), Set.of(accessory("B1"), accessory("B2"))), "Bundle kit");
        check(items.updateStatus(staff, accessory("B2"), ItemStatus.DAMAGED), "Damage one bundled battery");
    }

    private void checkOutKit(Path file) throws Exception {
        Session student = login("student");
        check(requests.submitRequest(student, device().getModel()) != null, "Student requests camera");
        CheckoutRequest request = requests.getRequestsByBorrower(student).get(0);
        check(loans.getBundledAccessories(student, request).isEmpty(), "Borrower cannot open checkout");
        Session worker = login("worker");
        check(loans.getBundledAccessories(worker, request).isEmpty()
                && loans.checkOut(worker, request, Set.of()) == null, "Pending request cannot be checked out");
        check(requests.reviewRequest(worker, request, true), "Worker approves");
        check(loans.getBundledAccessories(worker, request).equals(Set.of(accessory("B1"), accessory("B2"))),
                "Checkout shows the whole fixed bundle");
        check(loans.checkOut(new Session(worker.getAccount()), request, Set.of()) == null, "Forged counter session");
        check(loans.checkOut(worker, request, Set.of(accessory("B2"))) == null, "Damaged accessory rejected");
        Accessory foreign = new Accessory("B1", accessory("B1").getModel());
        check(loans.checkOut(worker, request, Set.of(foreign)) == null, "Detached accessory rejected");
        blockSave(file, () -> {
            check(loans.checkOut(worker, request, Set.of(accessory("B1"))) == null, "Checkout reports write failure");
            check(device().getStatus() == ItemStatus.RESERVED && accessory("B1").getStatus() == ItemStatus.AVAILABLE
                    && request.getStatus() == RequestStatus.APPROVED && data.getLoans().isEmpty(),
                    "Failed checkout changes nothing");
        });

        var workers = Executors.newFixedThreadPool(2);
        try {
            CountDownLatch start = new CountDownLatch(1);
            var first = workers.submit(() -> {
                start.await();
                return loans.checkOut(worker, request, Set.of(accessory("B1")));
            });
            var second = workers.submit(() -> {
                start.await();
                return loans.checkOut(worker, request, Set.of(accessory("B1")));
            });
            start.countDown();
            check((first.get() == null) != (second.get() == null), "A request is checked out once");
        } finally {
            workers.shutdownNow();
        }
        Loan loan = data.getLoans().get(0);
        check(loan.getLoanId().equals("LOAN-1") && loan.getItems().equals(List.of(device(), accessory("B1")))
                && loan.getDueDate().equals(LocalDate.now().plusDays(7)), "Loan holds the kit for seven days");
        check(device().getStatus() == ItemStatus.CHECKED_OUT && accessory("B1").getStatus() == ItemStatus.CHECKED_OUT
                && accessory("B2").getStatus() == ItemStatus.DAMAGED && request.getStatus() == RequestStatus.FULFILLED,
                "Checkout updates the kit and request");
        check(data.countBorrowingSlots(loan.getBorrower()) == 1, "The loan replaces its request slot");
        Session staff = login("staff");
        check(!items.updateStatus(staff, accessory("B1"), ItemStatus.MISSING)
                && !items.setDeviceAccessories(staff, device(), Set.of()), "Open loan protects kit and bundle");
    }

    private void requestExtension(Path file) throws Exception {
        Session ta = login("ta");
        Loan loan = data.getLoans().get(0);
        check(loans.getLoansByBorrower(ta).isEmpty() && !loans.requestReturn(ta, loan)
                && !loans.requestExtension(ta, loan), "Borrowers only act on their own loans");
        Session student = login("student");
        check(loans.getLoansByBorrower(student).equals(List.of(loan)), "Borrower sees the loan");
        check(loans.getPendingExaminations(student).isEmpty(), "Borrower cannot read the examination queue");
        blockSave(file, () -> {
            check(!loans.requestExtension(student, loan), "Extension reports write failure");
            check(loan.getStatus() == LoanStatus.ACTIVE, "Failed extension request changes nothing");
        });
        check(loans.requestExtension(student, loan) && loan.getStatus() == LoanStatus.EXTENSION_PENDING,
                "Extension requested");
        check(!loans.requestExtension(student, loan) && !loans.requestReturn(student, loan),
                "Pending loan cannot be requested again");
    }

    private void approveExtension(Path file) throws Exception {
        Loan loan = data.getLoans().get(0);
        check(loan.getStatus() == LoanStatus.EXTENSION_PENDING && loan.getItems().get(0) == device()
                && loan.getRequest() == data.getRequests().get(0), "Pending loan survives restart");
        Session worker = login("worker");
        check(loans.getPendingExaminations(worker).equals(List.of(loan)), "Counter sees the pending loan");
        check(!loans.confirmExamination(worker, loan, Map.of("C1", OK)), "Inspection must cover every unit");
        check(!loans.confirmExamination(worker, loan, Map.of("C1", OK, "B2", OK)), "Inspection must match the units");
        LocalDate due = loan.getDueDate();
        blockSave(file, () -> {
            check(!loans.confirmExamination(worker, loan, Map.of("C1", OK, "B1", OK)), "Inspection write failure");
            check(loan.getStatus() == LoanStatus.EXTENSION_PENDING && loan.getDueDate().equals(due),
                    "Failed inspection changes nothing");
        });
        check(loans.confirmExamination(worker, loan, Map.of("C1", OK, "B1", OK)), "Extension approved");
        check(loan.getStatus() == LoanStatus.ACTIVE && loan.getExtensionCount() == 1
                && loan.getDueDate().equals(due.plusDays(7)) && device().getStatus() == ItemStatus.CHECKED_OUT,
                "Extension keeps the kit out for another loan period");
        Session student = login("student");
        check(!loans.requestExtension(student, loan), "Student extension limit applies");
        check(loans.requestReturn(student, loan) && loan.getStatus() == LoanStatus.RETURN_PENDING, "Return requested");
    }

    private void checkIn() {
        Loan loan = data.getLoans().get(0);
        check(loan.getStatus() == LoanStatus.RETURN_PENDING && loan.getExtensionCount() == 1,
                "Return survives restart");
        Session worker = login("worker");
        check(loans.confirmExamination(worker, loan, Map.of("C1", OK, "B1", InspectionDisposition.DAMAGED)),
                "Return examined");
        check(loan.getStatus() == LoanStatus.CLOSED && LocalDate.now().equals(loan.getClosedOn())
                && device().getStatus() == ItemStatus.AVAILABLE && accessory("B1").getStatus() == ItemStatus.DAMAGED,
                "Check-in applies each disposition");
        check(!loans.confirmExamination(worker, loan, Map.of("C1", OK, "B1", OK)), "Closed loan cannot be examined");
        check(data.countBorrowingSlots(loan.getBorrower()) == 0, "Closed loan releases the slot");
    }

    private void refuseExtension() {
        Session student = login("student");
        check(requests.submitRequest(student, device().getModel()) != null, "Returned camera can be requested");
        CheckoutRequest request = requests.getRequestsByBorrower(student).get(1);
        Session worker = login("worker");
        check(requests.reviewRequest(worker, request, true), "Second request approved");
        Loan loan = loans.checkOut(worker, request, Set.of());
        check(loan != null && loan.getLoanId().equals("LOAN-2") && loan.getItems().equals(List.of(device())),
                "Device can leave without unavailable accessories");
        student = login("student");
        check(loans.requestExtension(student, loan), "Second extension requested");
        worker = login("worker");
        check(loans.confirmExamination(worker, loan, Map.of("C1", InspectionDisposition.MISSING)), "Missing camera");
        check(loan.getStatus() == LoanStatus.CLOSED && loan.getExtensionCount() == 0
                && device().getStatus() == ItemStatus.MISSING, "Refused extension closes the loan");
    }

    private void verifyHistory() {
        check(data.getLoans().stream().allMatch(loan -> loan.getStatus() == LoanStatus.CLOSED)
                && device().getStatus() == ItemStatus.MISSING, "Closed loans survive restart");
        check(data.nextLoanId().equals("LOAN-3"), "Loan IDs stay unique after restart");
        check(loans.getLoanHistory(login("worker"), "C1").isEmpty(), "Worker cannot view loan history");
        Session staff = login("staff");
        check(loans.getLoanHistory(staff, " c1 ").equals(data.getLoans()), "Device history lists every loan");
        check(loans.getLoanHistory(staff, "B1").equals(List.of(data.getLoans().get(0)))
                && loans.getLoanHistory(staff, "B2").isEmpty(), "Accessory history follows its loans");
    }

    private Device device() {
        return (Device) data.findItemByAssetId("C1");
    }

    private Accessory accessory(String assetId) {
        return (Accessory) data.findItemByAssetId(assetId);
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

    private static void rejectTampered(Path directory, Path file, String tampered) throws IOException {
        String original = Files.readString(file);
        check(!tampered.equals(original), "Tampering changed the file");
        Files.writeString(file, tampered);
        try (DataStore store = new DataStore(directory)) {
            store.load();
            throw new AssertionError("Inconsistent loan data should not load");
        } catch (IOException expected) {
            Files.writeString(file, original);
        }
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
