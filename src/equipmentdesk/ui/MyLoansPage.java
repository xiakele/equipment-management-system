package equipmentdesk.ui;

import equipmentdesk.domain.Borrower;
import equipmentdesk.domain.Item;
import equipmentdesk.domain.Loan;
import equipmentdesk.domain.LoanStatus;

import javax.swing.*;
import java.time.LocalDate;
import java.util.List;

final class MyLoansPage extends PageLayout {
    private final BorrowerWindow window;
    private final Borrower borrower;
    private final MetricCard openLoans = new MetricCard("Open loans");
    private final MetricCard remainingSlots = new MetricCard("Remaining loan slots");
    private final MetricCard overdueLoans = new MetricCard("Overdue");
    private final RecordTable<Loan> records = new RecordTable<>("Loan records", "loan", "loans");
    private final DetailCard detail = new DetailCard();

    MyLoansPage(BorrowerWindow window, Borrower borrower) {
        super("My loans");
        this.window = window;
        this.borrower = borrower;
        records.addTitleColumn("Equipment", Labels::loanTitle, Loan::getLoanId);
        records.addTextColumn("Checked out", loan -> Labels.date(loan.getCheckedOutOn()));
        records.addTextColumn("Due", loan -> Labels.shortDate(loan.getDueDate()));
        records.addBadgeColumn("Status", loan -> Labels.loanStatus(loan, LocalDate.now()));
        records.setEmptyText("You have no loans yet.");
        records.onSelect(this::showDetail);
        setMetrics(openLoans, remainingSlots, overdueLoans);
        setList(records);
        setDetail(detail);
    }

    void setLoans(List<Loan> loans, int remaining) {
        LocalDate today = LocalDate.now();
        openLoans.setValue((int) loans.stream().filter(loan -> loan.getStatus() != LoanStatus.CLOSED).count());
        remainingSlots.setValue(Math.max(remaining, 0));
        overdueLoans.setValue((int) loans.stream().filter(loan -> loan.isOverdue(today)).count());
        records.setRows(loans);
    }

    private void showDetail(Loan loan) {
        if (loan == null) {
            detail.showEmpty("Select a loan to see its items and due date.");
            return;
        }
        LocalDate today = LocalDate.now();
        boolean overdue = loan.isOverdue(today);
        boolean active = loan.getStatus() == LoanStatus.ACTIVE;
        detail.reset();
        detail.header(Labels.eyebrow(loan.getLoanId(), loan.getItems().size() > 1 ? "Bundle" : "Single item"),
                Labels.loanTitle(loan), Labels.loanStatus(loan, today));
        detail.fieldPair("Due date", Labels.date(loan.getDueDate()),
                "Extensions used", loan.getExtensionCount() + " of " + borrower.getMaxExtensions());
        detail.subheading("Items on this loan");
        for (Item item : loan.getItems()) {
            detail.itemRow(item.getModel().getName(), item.getAssetId(), null);
        }
        detail.note(loanNote(loan, overdue), overdue && active ? Badge.Tone.NEGATIVE : Badge.Tone.INFO);

        JButton extend = Theme.primaryButton("Request extension");
        extend.setEnabled(active && !overdue && loan.getExtensionCount() < borrower.getMaxExtensions());
        extend.addActionListener(event -> window.extendLoan(loan));
        JButton giveBack = Theme.secondaryButton("Request return");
        giveBack.setEnabled(active);
        giveBack.addActionListener(event -> window.returnLoan(loan));
        if (loan.getStatus() != LoanStatus.CLOSED) {
            detail.actions(extend, giveBack);
        }
        detail.done();
    }

    private static String loanNote(Loan loan, boolean overdue) {
        if (overdue && loan.getStatus() == LoanStatus.ACTIVE) {
            return "Overdue loans can't be extended. Return the full kit to the counter.";
        }
        return switch (loan.getStatus()) {
            case ACTIVE -> "Bring the full kit to the counter before it's due.";
            case EXTENSION_PENDING -> "Extension requested. Bring the full kit to the counter for examination.";
            case RETURN_PENDING -> "Return requested. Bring the full kit to the counter for examination.";
            case CLOSED -> "This loan is closed.";
        };
    }
}
