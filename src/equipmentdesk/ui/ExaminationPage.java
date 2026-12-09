package equipmentdesk.ui;

import equipmentdesk.domain.InspectionDisposition;
import equipmentdesk.domain.Item;
import equipmentdesk.domain.Loan;
import equipmentdesk.domain.LoanStatus;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class ExaminationPage extends PageLayout {
    private final AdminWindow window;
    private final RecordTable<Loan> queue = new RecordTable<>("Examination queue", "record", "records");
    private final DetailCard detail = new DetailCard();
    private final Map<String, JComboBox<InspectionDisposition>> choices = new LinkedHashMap<>();

    ExaminationPage(AdminWindow window) {
        super("Equipment examinations");
        this.window = window;
        queue.addTitleColumn("Equipment / loan", Labels::loanTitle, Loan::getLoanId);
        queue.addTextColumn("Borrower", loan -> loan.getBorrower().getName());
        queue.addTextColumn("Due", loan -> Labels.shortDate(loan.getDueDate()));
        queue.addBadgeColumn("Status", loan -> Labels.loanStatus(loan, LocalDate.now()));
        queue.setEmptyText("No loans are waiting for examination.");
        queue.onSelect(this::showDetail);
        setList(queue);
        setDetail(detail);
    }

    void setLoans(List<Loan> loans) {
        queue.setRows(loans);
    }

    private void showDetail(Loan loan) {
        choices.clear();
        if (loan == null) {
            detail.showEmpty("Select a loan to examine its items.");
            return;
        }
        boolean extension = loan.getStatus() == LoanStatus.EXTENSION_PENDING;
        detail.reset();
        detail.header(Labels.eyebrow(loan.getLoanId(), extension ? "Extension" : "Return"), Labels.loanTitle(loan),
                Labels.loanStatus(loan, LocalDate.now()));
        detail.fieldPair("Borrower", loan.getBorrower().getName(), "Due date", Labels.date(loan.getDueDate()));
        detail.subheading("Status by item");
        for (Item item : loan.getItems()) {
            JComboBox<InspectionDisposition> choice = dispositionChoice();
            choices.put(item.getAssetId(), choice);
            detail.itemRow(item.getModel().getName(), item.getAssetId(), choice);
        }
        detail.note(extension
                ? "All items must be Available to extend. Damage or loss closes the loan."
                : "Confirming closes the loan and gives each item its new status.", Badge.Tone.INFO);
        JButton confirm = Theme.primaryButton("Confirm inspection");
        confirm.addActionListener(event -> confirmInspection(loan));
        detail.actions(confirm);
        detail.done();
    }

    private void confirmInspection(Loan loan) {
        Map<String, InspectionDisposition> dispositions = new LinkedHashMap<>();
        choices.forEach((assetId, choice) ->
                dispositions.put(assetId, (InspectionDisposition) choice.getSelectedItem()));
        if (dispositions.containsValue(null)) {
            showNotice("Missing item statuses. Choose a status for every item before confirming.",
                    Badge.Tone.NEGATIVE);
            return;
        }
        window.recordDispositions(loan, dispositions);
    }

    private static JComboBox<InspectionDisposition> dispositionChoice() {
        JComboBox<InspectionDisposition> choice = new JComboBox<>(InspectionDisposition.values());
        choice.setSelectedIndex(-1);
        choice.setFont(Theme.label());
        choice.setForeground(Theme.PRIMARY);
        choice.setPreferredSize(new Dimension(126, 34));
        choice.setRenderer(Theme.listRenderer(value -> Labels.disposition((InspectionDisposition) value), "Select status"));
        return choice;
    }
}
