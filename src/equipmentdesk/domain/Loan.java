package equipmentdesk.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class Loan {
    private final String loanId;
    private final CheckoutRequest request;
    private final LocalDate checkedOutOn;
    private final List<Item> items = new ArrayList<>();
    private LoanStatus status = LoanStatus.ACTIVE;
    private LocalDate dueDate;
    private int extensionCount;
    private LocalDate closedOn;

    public Loan(String loanId, CheckoutRequest request, LocalDate checkedOutOn, LocalDate dueDate) {
        this(loanId, request, checkedOutOn, dueDate, 0);
    }

    public Loan(String loanId, CheckoutRequest request, LocalDate checkedOutOn, LocalDate dueDate,
                int extensionCount) {
        if (loanId == null || loanId.isBlank()) {
            throw new IllegalArgumentException("Loan ID is required.");
        }
        this.loanId = loanId;
        this.request = Objects.requireNonNull(request, "request");
        this.checkedOutOn = Objects.requireNonNull(checkedOutOn, "checkedOutOn");
        this.dueDate = Objects.requireNonNull(dueDate, "dueDate");
        if (dueDate.isBefore(checkedOutOn) || extensionCount < 0
                || extensionCount > request.getBorrower().getMaxExtensions()) {
            throw new IllegalArgumentException("Invalid due date or extension count for loan " + loanId);
        }
        this.extensionCount = extensionCount;
    }

    public String getLoanId() {
        return loanId;
    }

    public CheckoutRequest getRequest() {
        return request;
    }

    public Borrower getBorrower() {
        return request.getBorrower();
    }

    public LocalDate getCheckedOutOn() {
        return checkedOutOn;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public int getExtensionCount() {
        return extensionCount;
    }

    public LocalDate getClosedOn() {
        return closedOn;
    }

    public boolean isOverdue(LocalDate today) {
        return status != LoanStatus.CLOSED && today.isAfter(dueDate);
    }

    public LoanStatus getStatus() {
        return status;
    }

    public List<Item> getItems() {
        return Collections.unmodifiableList(items);
    }

    public void addItem(Item item) {
        Objects.requireNonNull(item, "item");
        // The assigned unit comes first; any later item is an accessory lent with it.
        boolean primary = item == request.getAssignedUnit();
        if (status != LoanStatus.ACTIVE || items.contains(item) || items.isEmpty() != primary
                || !(primary || item instanceof Accessory)) {
            throw new IllegalStateException("Cannot add item " + item.getAssetId() + " to loan " + loanId);
        }
        items.add(item);
    }

    public void markExtensionPending() {
        transition(status == LoanStatus.ACTIVE && extensionCount < getBorrower().getMaxExtensions(),
                LoanStatus.EXTENSION_PENDING);
    }

    public void markReturnPending() {
        transition(status == LoanStatus.ACTIVE, LoanStatus.RETURN_PENDING);
    }

    public void extend(int days) {
        if (days <= 0) {
            throw new IllegalArgumentException("Extension days must be positive.");
        }
        transition(status == LoanStatus.EXTENSION_PENDING, LoanStatus.ACTIVE);
        dueDate = dueDate.plusDays(days);
        extensionCount++;
    }

    public void close(LocalDate today) {
        Objects.requireNonNull(today, "today");
        transition(status == LoanStatus.EXTENSION_PENDING || status == LoanStatus.RETURN_PENDING, LoanStatus.CLOSED);
        closedOn = today;
    }

    private void transition(boolean allowed, LoanStatus next) {
        if (!allowed) {
            throw new IllegalStateException("Cannot change loan " + loanId + " from " + status + " to " + next);
        }
        status = next;
    }
}
