package equipmentdesk.domain;

import java.time.LocalDate;
import java.util.Objects;

public class CheckoutRequest {
    private final String requestId;
    private final Borrower borrower;
    private final EquipmentModel model;
    private final Item assignedUnit;
    private final LocalDate submittedOn;
    private RequestStatus status = RequestStatus.PENDING;

    public CheckoutRequest(String requestId, Borrower borrower, EquipmentModel model,
                           Item assignedUnit, LocalDate submittedOn) {
        if (requestId == null || requestId.isBlank()) {
            throw new IllegalArgumentException("Request ID is required.");
        }
        this.requestId = requestId;
        this.borrower = Objects.requireNonNull(borrower, "borrower");
        this.model = Objects.requireNonNull(model, "model");
        this.assignedUnit = Objects.requireNonNull(assignedUnit, "assignedUnit");
        if (assignedUnit.getModel() != model) {
            throw new IllegalArgumentException("Assigned unit must belong to the requested model.");
        }
        this.submittedOn = Objects.requireNonNull(submittedOn, "submittedOn");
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

    public boolean isOpen() {
        return status == RequestStatus.PENDING || status == RequestStatus.APPROVED;
    }

    public void approve() {
        transition(RequestStatus.PENDING, RequestStatus.APPROVED);
    }

    public void reject() {
        transition(RequestStatus.PENDING, RequestStatus.REJECTED);
    }

    public void markFulfilled() {
        transition(RequestStatus.APPROVED, RequestStatus.FULFILLED);
    }

    private void transition(RequestStatus expected, RequestStatus next) {
        if (status != expected) {
            throw new IllegalStateException("Cannot change request " + requestId + " from " + status + " to " + next);
        }
        status = next;
    }
}
