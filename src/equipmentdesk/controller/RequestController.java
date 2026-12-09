package equipmentdesk.controller;

import equipmentdesk.domain.Borrower;
import equipmentdesk.domain.CheckoutRequest;
import equipmentdesk.domain.EquipmentModel;
import equipmentdesk.storage.AppData;
import equipmentdesk.storage.DataStore;

import java.util.List;

public class RequestController {
    private final AppData appData;
    private final DataStore dataStore;

    public RequestController(AppData appData, DataStore dataStore) {
        this.appData = appData;
        this.dataStore = dataStore;
    }

    public String submitRequest(Borrower borrower, EquipmentModel model) {
        // TODO
        return null;
    }

    public List<CheckoutRequest> getRequestsByBorrower(Borrower borrower) {
        // TODO
        return List.of();
    }

    public int getBorrowingSlots(Borrower borrower) {
        // TODO
        return 0;
    }

    public List<CheckoutRequest> getOpenRequests() {
        // TODO
        return List.of();
    }

    public boolean reviewRequest(CheckoutRequest request, boolean approve) {
        // TODO
        return false;
    }
}
