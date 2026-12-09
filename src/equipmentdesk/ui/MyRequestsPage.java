package equipmentdesk.ui;

import equipmentdesk.domain.CheckoutRequest;

import java.util.List;

final class MyRequestsPage extends PageLayout {
    private final RecordTable<CheckoutRequest> records = new RecordTable<>("Request records", "request", "requests");
    private final DetailCard detail = new DetailCard();

    MyRequestsPage() {
        super("My requests");
        records.addTitleColumn("Equipment / request", request -> request.getModel().getName(),
                CheckoutRequest::getRequestId);
        records.addTextColumn("Submitted", request -> Labels.date(request.getSubmittedOn()));
        records.addTextColumn("Assigned unit", request -> Labels.assetId(request.getAssignedUnit()));
        records.addBadgeColumn("Status", request -> Labels.requestStatus(request.getStatus()));
        records.setEmptyText("You haven't requested any equipment yet.");
        records.onSelect(this::showDetail);
        setList(records);
        setDetail(detail);
    }

    void setRequests(List<CheckoutRequest> requests) {
        records.setRows(requests);
    }

    private void showDetail(CheckoutRequest request) {
        if (request == null) {
            detail.showEmpty("Select a request to see its details.");
            return;
        }
        String unit = Labels.assetId(request.getAssignedUnit());
        detail.reset();
        detail.header(Labels.eyebrow(request.getRequestId(), unit), request.getModel().getName(),
                Labels.requestStatus(request.getStatus()));
        detail.fieldPair("Submitted", Labels.date(request.getSubmittedOn()), "Assigned unit", unit);
        switch (request.getStatus()) {
            case PENDING -> detail.note("Waiting for the lending counter to review. The unit stays reserved for you.",
                    Badge.Tone.PENDING);
            case APPROVED -> detail.note("Approved. Pick up " + unit + " at the lending counter.",
                    Badge.Tone.POSITIVE);
            case REJECTED -> detail.note("Rejected. The unit was released and your borrowing slot restored.",
                    Badge.Tone.MUTED);
            case FULFILLED -> detail.note("Checked out. Find this equipment under My loans.", Badge.Tone.INFO);
        }
        detail.done();
    }
}
