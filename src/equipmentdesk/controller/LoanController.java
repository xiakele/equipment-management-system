package equipmentdesk.controller;

import equipmentdesk.domain.Accessory;
import equipmentdesk.domain.Borrower;
import equipmentdesk.domain.CheckoutRequest;
import equipmentdesk.domain.InspectionDisposition;
import equipmentdesk.domain.Loan;
import equipmentdesk.storage.AppData;
import equipmentdesk.storage.DataStore;

import java.util.List;
import java.util.Map;
import java.util.Set;

public class LoanController {
    private final AppData appData;
    private final DataStore dataStore;

    public LoanController(AppData appData, DataStore dataStore) {
        this.appData = appData;
        this.dataStore = dataStore;
    }

    public boolean requestExtension(Loan loan) {
        // TODO
        return false;
    }

    public boolean requestReturn(Loan loan) {
        // TODO
        return false;
    }

    public List<Loan> getLoansByBorrower(Borrower borrower) {
        // TODO
        return List.of();
    }

    public Set<Accessory> getBundledAccessories(CheckoutRequest request) {
        // TODO
        return Set.of();
    }

    public Loan checkOut(CheckoutRequest request, Set<Accessory> selectedAccessories) {
        // TODO
        return null;
    }

    public List<Loan> getPendingExaminations() {
        // TODO
        return List.of();
    }

    public boolean confirmExamination(Loan loan, Map<String, InspectionDisposition> dispositions) {
        // TODO
        return false;
    }

    public List<Loan> getLoanHistory(String assetId) {
        // TODO
        return List.of();
    }
}
