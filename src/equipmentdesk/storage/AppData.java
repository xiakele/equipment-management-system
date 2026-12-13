package equipmentdesk.storage;

import equipmentdesk.domain.Accessory;
import equipmentdesk.domain.Account;
import equipmentdesk.domain.Borrower;
import equipmentdesk.domain.CheckoutRequest;
import equipmentdesk.domain.Device;
import equipmentdesk.domain.EquipmentModel;
import equipmentdesk.domain.Item;
import equipmentdesk.domain.ItemStatus;
import equipmentdesk.domain.Loan;
import equipmentdesk.domain.LoanStatus;
import equipmentdesk.domain.RequestStatus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class AppData {
    private final List<Account> accounts = new ArrayList<>();
    private final List<EquipmentModel> models = new ArrayList<>();
    private final List<Item> items = new ArrayList<>();
    private final List<CheckoutRequest> requests = new ArrayList<>();
    private final List<Loan> loans = new ArrayList<>();
    private final Map<String, AccountCredential> credentials = new HashMap<>();

    public List<EquipmentModel> findEquipmentByName(String keyword) {
        String query = keyword.strip().toLowerCase(Locale.ROOT);
        return models.stream().filter(model -> model.getName().toLowerCase(Locale.ROOT).contains(query)).toList();
    }

    public List<EquipmentModel> getModels() {
        return List.copyOf(models);
    }

    public List<Item> getItems() {
        return List.copyOf(items);
    }

    public Set<Accessory> bundledAccessoriesExcept(Device excluded) {
        Set<Accessory> bundled = new HashSet<>();
        for (Item item : items) {
            if (item instanceof Device device && device != excluded) {
                bundled.addAll(device.getAccessories());
            }
        }
        return bundled;
    }

    public List<Item> findAvailableUnits(EquipmentModel model) {
        Set<Accessory> bundled = bundledAccessoriesExcept(null);
        return items.stream().filter(item -> item.getModel() == model && item.getStatus() == ItemStatus.AVAILABLE
                && !bundled.contains(item)).toList();
    }

    public int countAvailableUnits(EquipmentModel model) {
        return findAvailableUnits(model).size();
    }

    public Item findItemByAssetId(String assetId) {
        return items.stream().filter(item -> item.getAssetId().equalsIgnoreCase(assetId)).findFirst().orElse(null);
    }

    public boolean isInUse(Item item) {
        return item.getStatus() == ItemStatus.RESERVED || item.getStatus() == ItemStatus.CHECKED_OUT
                || requests.stream().anyMatch(request -> request.isOpen() && request.getAssignedUnit() == item)
                || loans.stream().anyMatch(loan -> loan.getStatus() != LoanStatus.CLOSED && loan.getItems().contains(item));
    }

    public int countBorrowingSlots(Borrower borrower) {
        int used = 0;
        for (CheckoutRequest request : requests) {
            if (request.getBorrower() == borrower && request.isOpen()) {
                used++;
            }
        }
        // Each open loan replaces its fulfilled request and occupies one slot for the whole kit.
        for (Loan loan : loans) {
            if (loan.getBorrower() == borrower && loan.getStatus() != LoanStatus.CLOSED) {
                used++;
            }
        }
        return used;
    }

    public List<CheckoutRequest> getRequests() {
        return List.copyOf(requests);
    }

    public List<CheckoutRequest> findRequestsByBorrower(Borrower borrower) {
        return requests.stream().filter(request -> request.getBorrower() == borrower).toList();
    }

    public List<CheckoutRequest> findRequestsByStatus(RequestStatus status) {
        return requests.stream().filter(request -> request.getStatus() == status).toList();
    }

    public List<Loan> getLoans() {
        return List.copyOf(loans);
    }

    public List<Loan> findLoansByBorrower(Borrower borrower) {
        return loans.stream().filter(loan -> loan.getBorrower() == borrower).toList();
    }

    public List<Loan> findLoansAwaitingExamination() {
        return loans.stream().filter(loan -> loan.getStatus() == LoanStatus.EXTENSION_PENDING
                || loan.getStatus() == LoanStatus.RETURN_PENDING).toList();
    }

    public List<Loan> findLoansByAssetId(String assetId) {
        return loans.stream().filter(loan -> loan.getItems().stream()
                .anyMatch(item -> item.getAssetId().equalsIgnoreCase(assetId))).toList();
    }

    public Account findAccount(String netId) {
        return accounts.stream().filter(account -> account.getNetId().equals(netId)).findFirst().orElse(null);
    }

    public List<Account> getAccounts() {
        // Keep the same Account objects while giving callers a stable list of directory entries.
        return List.copyOf(accounts);
    }

    public String nextRequestId() {
        // Requests stay on file after rejection and fulfillment.
        int number = requests.size() + 1;
        Set<String> ids = new HashSet<>();
        for (CheckoutRequest request : requests) {
            ids.add(request.getRequestId());
        }
        while (ids.contains("REQ-" + number)) {
            number++;
        }
        return "REQ-" + number;
    }

    public String nextLoanId() {
        int number = loans.size() + 1;
        Set<String> ids = new HashSet<>();
        for (Loan loan : loans) {
            ids.add(loan.getLoanId());
        }
        while (ids.contains("LOAN-" + number)) {
            number++;
        }
        return "LOAN-" + number;
    }

    public void addEquipmentModel(EquipmentModel model) {
        models.add(model);
    }

    public void addItem(Item item) {
        items.add(item);
    }

    public void addRequest(CheckoutRequest request) {
        requests.add(request);
    }

    public void addLoan(Loan loan) {
        loans.add(loan);
    }

    public void addAccount(Account account) {
        accounts.add(account);
    }

    public AccountCredential findCredential(String netId) {
        return credentials.get(netId);
    }

    public void setCredential(String netId, AccountCredential credential) {
        credentials.put(netId, credential);
    }
}
