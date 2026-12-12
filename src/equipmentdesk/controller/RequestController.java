package equipmentdesk.controller;

import equipmentdesk.domain.Admin;
import equipmentdesk.domain.Borrower;
import equipmentdesk.domain.CheckoutRequest;
import equipmentdesk.domain.EquipmentModel;
import equipmentdesk.domain.Item;
import equipmentdesk.domain.ItemStatus;
import equipmentdesk.domain.RequestStatus;
import equipmentdesk.domain.Session;
import equipmentdesk.storage.AppData;
import equipmentdesk.storage.DataStore;
import equipmentdesk.storage.InventorySnapshot;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class RequestController {
    private final AppData appData;
    private final DataStore dataStore;
    private final AuthenticationController auth;

    public RequestController(AppData appData, DataStore dataStore, AuthenticationController auth) {
        this.appData = appData;
        this.dataStore = dataStore;
        this.auth = auth;
    }

    public String submitRequest(Session session, EquipmentModel model) {
        synchronized (appData) {
            Borrower borrower = currentBorrower(session);
            if (borrower == null || model == null || !appData.getModels().contains(model)
                    || appData.countBorrowingSlots(borrower) >= borrower.getMaxItems()) {
                return null;
            }
            List<Item> available = appData.findAvailableUnits(model);
            if (available.isEmpty()) {
                return null;
            }
            Item unit = available.get(ThreadLocalRandom.current().nextInt(available.size()));
            CheckoutRequest request = new CheckoutRequest(appData.nextRequestId(), borrower, model, unit, LocalDate.now());
            InventorySnapshot staged = new InventorySnapshot(appData);
            staged.putItem(unit, ItemStatus.RESERVED);
            staged.putRequest(request, RequestStatus.PENDING);
            if (!dataStore.saveInventory(staged)) {
                return null;
            }
            unit.setStatus(ItemStatus.RESERVED);
            appData.addRequest(request);
            return request.getRequestId();
        }
    }

    public List<CheckoutRequest> getRequestsByBorrower(Session session) {
        synchronized (appData) {
            Borrower borrower = currentBorrower(session);
            return borrower == null ? List.of() : appData.findRequestsByBorrower(borrower);
        }
    }

    public int getBorrowingSlots(Session session) {
        synchronized (appData) {
            Borrower borrower = currentBorrower(session);
            return borrower == null ? 0 : appData.countBorrowingSlots(borrower);
        }
    }

    public List<CheckoutRequest> getOpenRequests(Session session) {
        synchronized (appData) {
            if (!canReview(session)) {
                return List.of();
            }
            List<CheckoutRequest> queue = new ArrayList<>(appData.findRequestsByStatus(RequestStatus.PENDING));
            queue.addAll(appData.findRequestsByStatus(RequestStatus.APPROVED));
            return List.copyOf(queue);
        }
    }

    public boolean reviewRequest(Session session, CheckoutRequest request, boolean approve) {
        synchronized (appData) {
            if (!canReview(session) || request == null || !appData.getRequests().contains(request)
                    || request.getStatus() != RequestStatus.PENDING) {
                return false;
            }
            Item unit = request.getAssignedUnit();
            if (unit.getStatus() != ItemStatus.RESERVED || appData.findItemByAssetId(unit.getAssetId()) != unit) {
                return false;
            }
            InventorySnapshot staged = new InventorySnapshot(appData);
            staged.putRequest(request, approve ? RequestStatus.APPROVED : RequestStatus.REJECTED);
            if (!approve) {
                staged.putItem(unit, ItemStatus.AVAILABLE);
            }
            if (!dataStore.saveInventory(staged)) {
                return false;
            }
            if (approve) {
                request.approve();
            } else {
                request.reject();
                unit.setStatus(ItemStatus.AVAILABLE);
            }
            return true;
        }
    }

    private Borrower currentBorrower(Session session) {
        return auth.isCurrentSession(session) && session.getAccount() instanceof Borrower borrower ? borrower : null;
    }

    private boolean canReview(Session session) {
        return auth.isCurrentSession(session) && session.getAccount() instanceof Admin;
    }
}
