package equipmentdesk.ui;

import equipmentdesk.domain.CheckoutRequest;
import equipmentdesk.domain.RequestStatus;

import javax.swing.*;
import java.util.List;

final class RequestQueuePage extends PageLayout {
    private final AdminWindow window;
    private final MetricCard pendingReview = new MetricCard("Pending review");
    private final MetricCard readyForPickup = new MetricCard("Ready for pickup");
    private final RecordTable<CheckoutRequest> queue = new RecordTable<>("Request queue", "request", "requests");
    private final DetailCard detail = new DetailCard();

    RequestQueuePage(AdminWindow window) {
        super("Checkout requests");
        this.window = window;
        queue.addTitleColumn("Equipment / request", request -> request.getModel().getName(),
                CheckoutRequest::getRequestId);
        queue.addTextColumn("Borrower", request -> request.getBorrower().getName());
        queue.addTextColumn("Assigned unit", request -> Labels.assetId(request.getAssignedUnit()));
        queue.addBadgeColumn("Status", request -> Labels.requestStatus(request.getStatus()));
        queue.setEmptyText("No open requests. New requests appear here.");
        queue.onSelect(this::showDetail);
        setMetrics(pendingReview, readyForPickup);
        setList(queue);
        setDetail(detail);
    }

    void setRequests(List<CheckoutRequest> requests) {
        pendingReview.setValue(count(requests, RequestStatus.PENDING));
        readyForPickup.setValue(count(requests, RequestStatus.APPROVED));
        queue.setRows(requests);
    }

    private void showDetail(CheckoutRequest request) {
        if (request == null) {
            detail.showEmpty("Select a request to review it.");
            return;
        }
        String unit = Labels.assetId(request.getAssignedUnit());
        detail.reset();
        detail.header(Labels.eyebrow(request.getRequestId(), unit), request.getModel().getName(),
                Labels.requestStatus(request.getStatus()));
        detail.field("Borrower", request.getBorrower().getName() + " · " + Labels.role(request.getBorrower()));
        detail.field("Assigned unit status", request.getAssignedUnit() == null
                ? "—"
                : Labels.itemStatus(request.getAssignedUnit().getStatus()).text());
        detail.field("Submitted", Labels.date(request.getSubmittedOn()));

        JButton reject = Theme.destructiveButton("Reject request");
        reject.addActionListener(event -> window.review(request, false));
        if (request.getStatus() == RequestStatus.PENDING) {
            JButton approve = Theme.primaryButton("Approve request");
            approve.addActionListener(event -> window.review(request, true));
            detail.actions(approve, reject);
        } else {
            detail.note("Approved and reserved. Hand over the kit when the borrower arrives.", Badge.Tone.POSITIVE);
            JButton checkout = Theme.primaryButton("Process checkout");
            checkout.addActionListener(event -> window.openCheckout(request));
            detail.actions(checkout, reject);
        }
        detail.done();
    }

    private static int count(List<CheckoutRequest> requests, RequestStatus status) {
        return (int) requests.stream().filter(request -> request.getStatus() == status).count();
    }
}
