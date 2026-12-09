package equipmentdesk.domain;

import java.time.LocalDate;

public class CheckoutRequest {
    private final String requestId;
    private final Borrower borrower;
    private final EquipmentModel model;
    private final Item assignedUnit;
    private final LocalDate submittedOn;
    private RequestStatus status = RequestStatus.PENDING;

    public CheckoutRequest(String requestId, Borrower borrower, EquipmentModel model,
                           Item assignedUnit, LocalDate submittedOn) {
        this.requestId = requestId;
        this.borrower = borrower;
        this.model = model;
        this.assignedUnit = assignedUnit;
        this.submittedOn = submittedOn;
    }

    public String getRequestId() {
        return requestId;
    }

    public Borrower getBorrower() {
        return borrower;
    }

    public EquipmentModel getModel() {
        return model;
    }

    public Item getAssignedUnit() {
        return assignedUnit;
    }

    public LocalDate getSubmittedOn() {
        return submittedOn;
    }

    public RequestStatus getStatus() {
        return status;
    }

    public void approve() {
        status = RequestStatus.APPROVED;
    }

    public void reject() {
        status = RequestStatus.REJECTED;
    }

    public void markFulfilled() {
        status = RequestStatus.FULFILLED;
    }
}
