package equipmentdesk.storage;

import equipmentdesk.domain.Account;
import equipmentdesk.domain.Borrower;
import equipmentdesk.domain.CheckoutRequest;
import equipmentdesk.domain.EquipmentModel;
import equipmentdesk.domain.Item;
import equipmentdesk.domain.Loan;
import equipmentdesk.domain.RequestStatus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AppData {
    private final List<Account> accounts = new ArrayList<>();
    private final List<EquipmentModel> models = new ArrayList<>();
    private final List<Item> items = new ArrayList<>();
    private final List<CheckoutRequest> requests = new ArrayList<>();
    private final List<Loan> loans = new ArrayList<>();
    private final Map<String, AccountCredential> credentials = new HashMap<>();

    public List<EquipmentModel> findEquipmentByName(String keyword) {
        // TODO
        return List.of();
    }

    public List<Item> findAvailableUnits(EquipmentModel model) {
        // TODO
        return List.of();
    }

    public int countAvailableUnits(EquipmentModel model) {
        // TODO
        return 0;
    }

    public Item findItemByAssetId(String assetId) {
        // TODO
        return null;
    }

    public int countBorrowingSlots(Borrower borrower) {
        // TODO
        return 0;
    }

    public List<CheckoutRequest> findRequestsByBorrower(Borrower borrower) {
        // TODO
        return List.of();
    }

    public List<CheckoutRequest> findRequestsByStatus(RequestStatus status) {
        // TODO
        return List.of();
    }

    public List<Loan> findLoansByBorrower(Borrower borrower) {
        // TODO
        return List.of();
    }

    public List<Loan> findLoansAwaitingExamination() {
        // TODO
        return List.of();
    }

    public List<Loan> findLoansByAssetId(String assetId) {
        // TODO
        return List.of();
    }

    public Account findAccount(String netId) {
        return accounts.stream().filter(account -> account.getNetId().equals(netId)).findFirst().orElse(null);
    }

    public List<Account> getAccounts() {
        // Keep the same Account objects while giving callers a stable list of directory entries.
        return List.copyOf(accounts);
    }

    public String nextRequestId() {
        // TODO
        return null;
    }

    public String nextLoanId() {
        // TODO
        return null;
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
