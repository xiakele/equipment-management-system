package equipmentdesk.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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
        this.loanId = loanId;
        this.request = request;
        this.checkedOutOn = checkedOutOn;
        this.dueDate = dueDate;
    }

    public String getLoanId() {
        return loanId;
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
        items.add(item);
    }

    public void markExtensionPending() {
        status = LoanStatus.EXTENSION_PENDING;
    }

    public void markReturnPending() {
        status = LoanStatus.RETURN_PENDING;
    }

    public void extend(int days) {
        dueDate = dueDate.plusDays(days);
        extensionCount++;
        status = LoanStatus.ACTIVE;
    }

    public void close(LocalDate today) {
        closedOn = today;
        status = LoanStatus.CLOSED;
    }
}
