package equipmentdesk.ui;

import equipmentdesk.controller.AuthenticationController;
import equipmentdesk.controller.ItemController;
import equipmentdesk.controller.LoanController;
import equipmentdesk.controller.RequestController;
import equipmentdesk.domain.Borrower;
import equipmentdesk.domain.CatalogEntry;
import equipmentdesk.domain.EquipmentModel;
import equipmentdesk.domain.Loan;
import equipmentdesk.domain.Session;

import javax.swing.*;
import java.awt.*;

public class BorrowerWindow extends JFrame {
    private static final String BROWSE = "Browse equipment";
    private static final String MY_REQUESTS = "My requests";
    private static final String MY_LOANS = "My loans";

    private final Session session;
    private final Borrower borrower;
    private final ItemController itemController;
    private final RequestController requestController;
    private final LoanController loanController;
    private final AuthenticationController authenticationController;
    private final Runnable onSignOut;

    private final Sidebar sidebar;
    private final CardLayout cards = new CardLayout();
    private final JPanel pages = new JPanel(cards);
    private final BrowsePage browsePage = new BrowsePage(this);
    private final MyRequestsPage myRequestsPage = new MyRequestsPage();
    private final MyLoansPage myLoansPage;
    private CatalogEntry selectedEntry;

    public BorrowerWindow(Session session, ItemController itemController, RequestController requestController,
                          LoanController loanController, AuthenticationController authenticationController,
                          Runnable onSignOut) {
        super("Equipment Desk");
        this.session = session;
        this.borrower = (Borrower) session.getAccount();
        this.itemController = itemController;
        this.requestController = requestController;
        this.loanController = loanController;
        this.authenticationController = authenticationController;
        this.onSignOut = onSignOut;
        myLoansPage = new MyLoansPage(this, borrower);

        sidebar = new Sidebar(borrower, this::signOut);
        sidebar.addSection("Borrower");
        sidebar.addItem(BROWSE, this::openBrowse);
        sidebar.addItem(MY_REQUESTS, this::openMyRequests);
        sidebar.addItem(MY_LOANS, this::openMyLoans);

        pages.add(browsePage, BROWSE);
        pages.add(myRequestsPage, MY_REQUESTS);
        pages.add(myLoansPage, MY_LOANS);
        JPanel content = new JPanel(new BorderLayout());
        content.add(sidebar, BorderLayout.WEST);
        content.add(pages, BorderLayout.CENTER);
        Theme.setUpWindow(this, content);
        openBrowse();
    }

    public void search(String keyword) {
        browsePage.showCatalog(itemController.searchEquipment(session, keyword));
    }

    public void selectEquipment(EquipmentModel model) {
        selectedEntry = itemController.getAvailability(session, model);
        browsePage.showDetail(selectedEntry);
    }

    public void requestCheckout(EquipmentModel model) {
        int usedSlots = requestController.getBorrowingSlots(session);
        int maxSlots = borrower.getMaxItems();
        int availableUnits = selectedEntry != null && selectedEntry.model() == model ? selectedEntry.availableCount() : 0;

        FormDialog dialog = new FormDialog(this, "Request checkout", "Submit request");
        dialog.addReadOnly("Equipment model", model.getName());
        dialog.addReadOnly("Available units", String.valueOf(availableUnits));
        dialog.addReadOnly("Borrowing slots used", usedSlots + " of " + maxSlots);
        if (usedSlots >= maxSlots) {
            dialog.addNote("Checkout limit reached. Return equipment to free a slot.", Badge.Tone.NEGATIVE);
            dialog.setConfirmEnabled(false);
        } else {
            dialog.addNote("A unit is reserved when you submit. Pick it up at the lending counter after approval.",
                    Badge.Tone.INFO);
        }
        if (dialog.open()) {
            confirmRequest(model);
        }
    }

    public void confirmRequest(EquipmentModel model) {
        String requestId = requestController.submitRequest(session, model);
        openMyRequests();
        if (requestId != null) {
            myRequestsPage.showNotice(requestId + " submitted. A unit is reserved for you.", Badge.Tone.POSITIVE);
            return;
        }
        CatalogEntry entry = itemController.getAvailability(session, model);
        String reason = "The request could not be saved. Nothing changed.";
        if (requestController.getBorrowingSlots(session) >= borrower.getMaxItems()) {
            reason = "Checkout limit reached. Return equipment to free a slot.";
        } else if (entry != null && entry.availableCount() == 0) {
            reason = "This model is out of stock. No unit was reserved.";
        }
        myRequestsPage.showNotice(reason, Badge.Tone.NEGATIVE);
    }

    public void openMyRequests() {
        myRequestsPage.clearNotice();
        myRequestsPage.setRequests(requestController.getRequestsByBorrower(session));
        showPage(MY_REQUESTS);
    }

    public void openMyLoans() {
        myLoansPage.clearNotice();
        int usedSlots = requestController.getBorrowingSlots(session);
        myLoansPage.setLoans(loanController.getLoansByBorrower(session), borrower.getMaxItems() - usedSlots);
        showPage(MY_LOANS);
    }

    public void extendLoan(Loan loan) {
        boolean requested = loanController.requestExtension(session, loan);
        openMyLoans();
        if (requested) {
            myLoansPage.showNotice("Extension requested. Bring the full kit to the counter for examination.",
                    Badge.Tone.INFO);
        } else {
            myLoansPage.showNotice("Extension unavailable. Overdue loans and loans without extensions left"
                    + " can't be extended.", Badge.Tone.NEGATIVE);
        }
    }

    public void returnLoan(Loan loan) {
        boolean requested = loanController.requestReturn(session, loan);
        openMyLoans();
        if (requested) {
            myLoansPage.showNotice("Return requested. Bring the full kit to the lending counter.", Badge.Tone.INFO);
        } else {
            myLoansPage.showNotice("The return could not be requested. Nothing changed.", Badge.Tone.NEGATIVE);
        }
    }

    public void signOut() {
        authenticationController.signOut();
        dispose();
        onSignOut.run();
    }

    private void openBrowse() {
        browsePage.clearNotice();
        browsePage.refresh();
        showPage(BROWSE);
    }

    private void showPage(String page) {
        cards.show(pages, page);
        sidebar.select(page);
    }
}
