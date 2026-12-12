package equipmentdesk.domain;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;

import static equipmentdesk.domain.ItemStatus.*;

public class InventoryDomainTest {
    private static final EquipmentModel CAMERA = new EquipmentModel("Camera", ItemType.DEVICE, "Photo");
    private static final EquipmentModel BATTERY = new EquipmentModel("Battery", ItemType.ACCESSORY, "Power");
    private static final Borrower STUDENT = new Student("s1", "Sam");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 12);

    public static void main(String[] args) {
        testRequests();
        testItems();
        testBundles();
        testInvalidConstruction();
        System.out.println("Inventory domain tests passed.");
    }

    private static void testRequests() {
        Device camera = new Device("C1", CAMERA);
        camera.setStatus(RESERVED);
        CheckoutRequest first = new CheckoutRequest("R1", STUDENT, CAMERA, camera, TODAY);
        expect(IllegalStateException.class, first::markFulfilled);
        check(first.getStatus() == RequestStatus.PENDING, "Premature fulfillment changed the request");
        first.reject();
        checkTerminal(first, RequestStatus.REJECTED);
        camera.setStatus(AVAILABLE);

        camera.setStatus(RESERVED);
        CheckoutRequest second = new CheckoutRequest("R2", STUDENT, CAMERA, camera, TODAY);
        second.approve();
        expect(IllegalStateException.class, second::approve);
        expect(IllegalStateException.class, second::reject);
        check(second.getStatus() == RequestStatus.APPROVED, "Approval was lost");
        camera.setStatus(CHECKED_OUT);
        second.markFulfilled();
        checkTerminal(second, RequestStatus.FULFILLED);
    }

    private static void checkTerminal(CheckoutRequest request, RequestStatus expected) {
        expect(IllegalStateException.class, request::approve);
        expect(IllegalStateException.class, request::reject);
        expect(IllegalStateException.class, request::markFulfilled);
        check(request.getStatus() == expected, "Terminal request changed");
    }

    private static void testItems() {
        for (ItemType type : ItemType.values()) {
            Set<ItemStatus> availableTargets = type == ItemType.DEVICE
                    ? Set.of(RESERVED, DAMAGED, MISSING, RETIRED)
                    : Set.of(RESERVED, CHECKED_OUT, DAMAGED, MISSING, RETIRED);
            checkTransitions(type, AVAILABLE, availableTargets);
            checkTransitions(type, RESERVED, Set.of(AVAILABLE, CHECKED_OUT));
            checkTransitions(type, CHECKED_OUT, Set.of(AVAILABLE, DAMAGED, MISSING));
            checkTransitions(type, DAMAGED, Set.of(AVAILABLE, MISSING, RETIRED));
            checkTransitions(type, MISSING, Set.of(AVAILABLE, DAMAGED, RETIRED));
            checkTransitions(type, RETIRED, Set.of(AVAILABLE, DAMAGED, MISSING));
        }
    }

    private static void checkTransitions(ItemType type, ItemStatus from, Set<ItemStatus> allowed) {
        for (ItemStatus to : ItemStatus.values()) {
            Item item = type == ItemType.DEVICE ? new Device("C1", CAMERA) : new Accessory("B1", BATTERY);
            if (from == CHECKED_OUT) {
                item.setStatus(RESERVED);
            }
            if (from != AVAILABLE) {
                item.setStatus(from);
            }
            if (allowed.contains(to)) {
                item.setStatus(to);
            } else {
                expect(IllegalStateException.class, () -> item.setStatus(to));
            }
            check(item.getStatus() == (allowed.contains(to) ? to : from), type + " " + from + " -> " + to);
        }
    }

    private static void testBundles() {
        Device camera = new Device("C1", CAMERA);
        Accessory battery = new Accessory("B1", BATTERY);
        Accessory spare = new Accessory("B2", BATTERY);
        Set<Accessory> selection = new HashSet<>(Set.of(battery));
        camera.setAccessories(selection);
        selection.clear();
        expect(UnsupportedOperationException.class, () -> camera.getAccessories().clear());
        selection.add(null);
        expect(IllegalArgumentException.class, () -> camera.setAccessories(selection));
        expect(NullPointerException.class, () -> camera.setAccessories(null));

        camera.setStatus(RESERVED);
        expect(IllegalStateException.class, () -> camera.setAccessories(Set.of()));
        camera.setStatus(CHECKED_OUT);
        expect(IllegalStateException.class, () -> camera.setAccessories(Set.of(spare)));
        battery.setStatus(CHECKED_OUT);
        camera.setStatus(AVAILABLE);
        expect(IllegalStateException.class, () -> camera.setAccessories(Set.of()));
        battery.setStatus(AVAILABLE);
        spare.setStatus(RESERVED);
        expect(IllegalStateException.class, () -> camera.setAccessories(Set.of(spare)));
        check(camera.getAccessories().equals(Set.of(battery)), "Failed edit changed the bundle");
        camera.setAccessories(Set.of());
        check(camera.getAccessories().isEmpty(), "Could not remove the returned accessory");
    }

    private static void testInvalidConstruction() {
        expect(IllegalArgumentException.class, () -> new Device(" ", CAMERA));
        expect(IllegalArgumentException.class, () -> new Device("C1", BATTERY));
        expect(IllegalArgumentException.class, () -> new Accessory("B1", CAMERA));
        expect(IllegalArgumentException.class, () -> new EquipmentModel("", ItemType.DEVICE, "Photo"));
        Device camera = new Device("C1", CAMERA);
        expect(IllegalArgumentException.class, () -> new CheckoutRequest("R1", STUDENT, BATTERY, camera, TODAY));
        expect(IllegalArgumentException.class, () -> new CheckoutRequest(" ", STUDENT, CAMERA, camera, TODAY));
        expect(NullPointerException.class, () -> camera.setStatus(null));
        check(camera.getStatus() == AVAILABLE, "Null status changed the item");
    }

    private static void expect(Class<? extends RuntimeException> expected, Runnable operation) {
        try {
            operation.run();
        } catch (RuntimeException failure) {
            if (expected.isInstance(failure)) {
                return;
            }
            throw failure;
        }
        throw new AssertionError("Expected " + expected.getSimpleName());
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
