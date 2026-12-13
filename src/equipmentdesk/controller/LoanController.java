package equipmentdesk.controller;

import equipmentdesk.domain.Accessory;
import equipmentdesk.domain.Admin;
import equipmentdesk.domain.Borrower;
import equipmentdesk.domain.CheckoutRequest;
import equipmentdesk.domain.Device;
import equipmentdesk.domain.InspectionDisposition;
import equipmentdesk.domain.Item;
import equipmentdesk.domain.ItemStatus;
import equipmentdesk.domain.Loan;
import equipmentdesk.domain.LoanStatus;
import equipmentdesk.domain.Permission;
import equipmentdesk.domain.RequestStatus;
import equipmentdesk.domain.Session;
import equipmentdesk.storage.AppData;
import equipmentdesk.storage.DataStore;
import equipmentdesk.storage.InventorySnapshot;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class LoanController {
    private final AppData appData;
    private final DataStore dataStore;
    private final AuthenticationController auth;

    public LoanController(AppData appData, DataStore dataStore, AuthenticationController auth) {
        this.appData = appData;
        this.dataStore = dataStore;
        this.auth = auth;
    }

    public boolean requestExtension(Session session, Loan loan) {
        synchronized (appData) {
            Borrower borrower = currentBorrower(session);
            if (!ownsActiveLoan(borrower, loan) || loan.getExtensionCount() >= borrower.getMaxExtensions()
                    || loan.isOverdue(LocalDate.now())) {
                return false;
            }
            return markPending(loan, LoanStatus.EXTENSION_PENDING);
        }
    }

    public boolean requestReturn(Session session, Loan loan) {
        synchronized (appData) {
            return ownsActiveLoan(currentBorrower(session), loan) && markPending(loan, LoanStatus.RETURN_PENDING);
        }
    }

    public List<Loan> getLoansByBorrower(Session session) {
        synchronized (appData) {
            Borrower borrower = currentBorrower(session);
            return borrower == null ? List.of() : appData.findLoansByBorrower(borrower);
        }
    }

    public Set<Accessory> getBundledAccessories(Session session, CheckoutRequest request) {
        synchronized (appData) {
            if (!canOperateCounter(session) || !isReadyForCheckout(request)) {
                return Set.of();
            }
            return new LinkedHashSet<>(bundleOf(request.getAssignedUnit()));
        }
    }

    public Loan checkOut(Session session, CheckoutRequest request, Set<Accessory> selectedAccessories) {
        synchronized (appData) {
            if (!canOperateCounter(session) || !isReadyForCheckout(request) || selectedAccessories == null) {
                return null;
            }
            Item unit = request.getAssignedUnit();
            Set<Accessory> bundle = bundleOf(unit);
            if (!bundle.containsAll(selectedAccessories)
                    || selectedAccessories.stream().anyMatch(item -> item.getStatus() != ItemStatus.AVAILABLE)) {
                return null;
            }
            LocalDate today = LocalDate.now();
            LocalDate due = today.plusDays(request.getBorrower().getLoanDays());
            Loan loan = new Loan(appData.nextLoanId(), request, today, due);
            loan.addItem(unit);
            bundle.stream().filter(selectedAccessories::contains).forEach(loan::addItem);

            InventorySnapshot staged = new InventorySnapshot(appData);
            staged.putLoan(loan);
            loan.getItems().forEach(item -> staged.putItem(item, ItemStatus.CHECKED_OUT));
            staged.putRequest(request, RequestStatus.FULFILLED);
            if (!dataStore.saveInventory(staged)) {
                return null;
            }
            loan.getItems().forEach(item -> item.setStatus(ItemStatus.CHECKED_OUT));
            request.markFulfilled();
            appData.addLoan(loan);
            return loan;
        }
    }

    public List<Loan> getPendingExaminations(Session session) {
        synchronized (appData) {
            return canOperateCounter(session) ? appData.findLoansAwaitingExamination() : List.of();
        }
    }

    public boolean confirmExamination(Session session, Loan loan, Map<String, InspectionDisposition> dispositions) {
        synchronized (appData) {
            if (!canOperateCounter(session) || loan == null || dispositions == null
                    || !appData.findLoansAwaitingExamination().contains(loan)
                    || dispositions.size() != loan.getItems().size()
                    || !loan.getItems().stream().allMatch(item -> dispositions.get(item.getAssetId()) != null)) {
                return false;
            }
            boolean extend = loan.getStatus() == LoanStatus.EXTENSION_PENDING
                    && loan.getItems().stream().allMatch(item ->
                    dispositions.get(item.getAssetId()) == InspectionDisposition.AVAILABLE);
            int days = loan.getBorrower().getLoanDays();
            LocalDate today = LocalDate.now();

            InventorySnapshot staged = new InventorySnapshot(appData);
            if (extend) {
                staged.putExtendedLoan(loan, days);
            } else {
                loan.getItems().forEach(item ->
                        staged.putItem(item, dispositions.get(item.getAssetId()).toItemStatus()));
                staged.putClosedLoan(loan, today);
            }
            if (!dataStore.saveInventory(staged)) {
                return false;
            }
            if (extend) {
                loan.extend(days);
            } else {
                loan.getItems().forEach(item -> item.setStatus(dispositions.get(item.getAssetId()).toItemStatus()));
                loan.close(today);
            }
            return true;
        }
    }

    public List<Loan> getLoanHistory(Session session, String assetId) {
        synchronized (appData) {
            if (!canViewHistory(session) || assetId == null) {
                return List.of();
            }
            return appData.findLoansByAssetId(assetId.strip());
        }
    }

    private boolean markPending(Loan loan, LoanStatus status) {
        InventorySnapshot staged = new InventorySnapshot(appData);
        staged.putLoan(loan, status);
        if (!dataStore.saveInventory(staged)) {
            return false;
        }
        if (status == LoanStatus.EXTENSION_PENDING) {
            loan.markExtensionPending();
        } else {
            loan.markReturnPending();
        }
        return true;
    }

    private boolean ownsActiveLoan(Borrower borrower, Loan loan) {
        return borrower != null && loan != null && loan.getBorrower() == borrower
                && loan.getStatus() == LoanStatus.ACTIVE && appData.getLoans().contains(loan);
    }

    private boolean isReadyForCheckout(CheckoutRequest request) {
        if (request == null || !appData.getRequests().contains(request)
                || request.getStatus() != RequestStatus.APPROVED) {
            return false;
        }
        Item unit = request.getAssignedUnit();
        return unit.getStatus() == ItemStatus.RESERVED && appData.findItemByAssetId(unit.getAssetId()) == unit;
    }

    private static Set<Accessory> bundleOf(Item unit) {
        return unit instanceof Device device ? device.getAccessories() : Collections.emptySet();
    }

    private Borrower currentBorrower(Session session) {
        return auth.isCurrentSession(session) && session.getAccount() instanceof Borrower borrower ? borrower : null;
    }

    private boolean canOperateCounter(Session session) {
        return auth.isCurrentSession(session) && session.getAccount() instanceof Admin;
    }

    private boolean canViewHistory(Session session) {
        return auth.isCurrentSession(session) && session.getAccount() instanceof Admin admin
                && admin.hasPermission(Permission.VIEW_LOAN_HISTORY);
    }
}
