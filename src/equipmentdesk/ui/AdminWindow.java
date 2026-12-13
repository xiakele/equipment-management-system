package equipmentdesk.ui;

import equipmentdesk.controller.AccountController;
import equipmentdesk.controller.AuthenticationController;
import equipmentdesk.controller.ItemController;
import equipmentdesk.controller.LoanController;
import equipmentdesk.controller.RequestController;
import equipmentdesk.domain.Accessory;
import equipmentdesk.domain.Account;
import equipmentdesk.domain.AccountType;
import equipmentdesk.domain.Admin;
import equipmentdesk.domain.CatalogEntry;
import equipmentdesk.domain.CheckoutRequest;
import equipmentdesk.domain.Device;
import equipmentdesk.domain.EquipmentModel;
import equipmentdesk.domain.InspectionDisposition;
import equipmentdesk.domain.Item;
import equipmentdesk.domain.ItemStatus;
import equipmentdesk.domain.ItemType;
import equipmentdesk.domain.Loan;
import equipmentdesk.domain.LoanStatus;
import equipmentdesk.domain.Permission;
import equipmentdesk.domain.Session;
import equipmentdesk.storage.AccountCreationResult;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class AdminWindow extends JFrame {
    private static final String REQUESTS = "Checkout requests";
    private static final String EXAMINATIONS = "Examinations";
    private static final String INVENTORY = "Inventory";
    private static final String ACCOUNTS = "Accounts";

    private final Admin admin;
    private final Session session;
    private final ItemController itemController;
    private final RequestController requestController;
    private final LoanController loanController;
    private final AccountController accountController;
    private final AuthenticationController authenticationController;
    private final Runnable onSignOut;

    private final Sidebar sidebar;
    private final CardLayout cards = new CardLayout();
    private final JPanel pages = new JPanel(cards);
    private final RequestQueuePage requestQueuePage = new RequestQueuePage(this);
    private final ExaminationPage examinationPage = new ExaminationPage(this);
    private final InventoryPage inventoryPage = new InventoryPage(this);
    private final AccountsPage accountsPage;
    private boolean savingAccount;

    public AdminWindow(Session session, ItemController itemController, RequestController requestController,
                       LoanController loanController, AccountController accountController,
                       AuthenticationController authenticationController, Runnable onSignOut) {
        super("Equipment Desk");
        this.session = session;
        this.admin = (Admin) session.getAccount();
        this.itemController = itemController;
        this.requestController = requestController;
        this.loanController = loanController;
        this.accountController = accountController;
        this.authenticationController = authenticationController;
        this.onSignOut = onSignOut;
        accountsPage = new AccountsPage(this, admin);

        boolean managesInventory = admin.hasPermission(Permission.MANAGE_INVENTORY);
        boolean managesAccounts = admin.hasPermission(Permission.MANAGE_ACCOUNTS);
        sidebar = new Sidebar(admin, this::signOut);
        sidebar.addSection(managesInventory || managesAccounts ? "Staff workspace" : "Lending counter");
        sidebar.addItem(REQUESTS, this::openRequestQueue);
        sidebar.addItem(EXAMINATIONS, this::openPendingExaminations);
        pages.add(requestQueuePage, REQUESTS);
        pages.add(examinationPage, EXAMINATIONS);
        if (managesInventory || managesAccounts) {
            sidebar.addSection("Management");
        }
        if (managesInventory) {
            sidebar.addItem(INVENTORY, this::openInventory);
            pages.add(inventoryPage, INVENTORY);
        }
        if (managesAccounts) {
            sidebar.addItem(ACCOUNTS, this::openAccounts);
            pages.add(accountsPage, ACCOUNTS);
        }

        JPanel content = new JPanel(new BorderLayout());
        content.add(sidebar, BorderLayout.WEST);
        content.add(pages, BorderLayout.CENTER);
        Theme.setUpWindow(this, content);
        openRequestQueue();
    }

    public void openRequestQueue() {
        requestQueuePage.clearNotice();
        requestQueuePage.setRequests(requestController.getOpenRequests(session));
        showPage(REQUESTS);
    }

    public void review(CheckoutRequest request, boolean approve) {
        String unit = Labels.assetId(request.getAssignedUnit());
        boolean saved = requestController.reviewRequest(session, request, approve);
        openRequestQueue();
        if (!saved) {
            requestQueuePage.showNotice("The review could not be saved. The request is unchanged.",
                    Badge.Tone.NEGATIVE);
        } else if (approve) {
            requestQueuePage.showNotice("Request approved. " + unit + " stays reserved for pickup.",
                    Badge.Tone.POSITIVE);
        } else {
            requestQueuePage.showNotice("Request rejected. " + unit + " released. Borrowing slot restored.",
                    Badge.Tone.INFO);
        }
    }

    public void checkOut(CheckoutRequest request, Set<Accessory> selectedAccessories) {
        Loan loan = loanController.checkOut(session, request, selectedAccessories);
        openRequestQueue();
        if (loan == null) {
            requestQueuePage.showNotice("Checkout rejected. Nothing changed.", Badge.Tone.NEGATIVE);
        } else {
            requestQueuePage.showNotice("Checkout complete. " + loan.getLoanId() + " is due "
                    + Labels.date(loan.getDueDate()) + ".", Badge.Tone.POSITIVE);
        }
    }

    public void openPendingExaminations() {
        examinationPage.clearNotice();
        examinationPage.setLoans(loanController.getPendingExaminations(session));
        showPage(EXAMINATIONS);
    }

    public void recordDispositions(Loan loan, Map<String, InspectionDisposition> dispositions) {
        boolean extension = loan.getStatus() == LoanStatus.EXTENSION_PENDING;
        boolean saved = loanController.confirmExamination(session, loan, dispositions);
        openPendingExaminations();
        if (!saved) {
            examinationPage.showNotice("Inspection rejected. Nothing changed.", Badge.Tone.NEGATIVE);
        } else if (loan.getStatus() == LoanStatus.ACTIVE) {
            examinationPage.showNotice("Extension approved. New due date " + Labels.date(loan.getDueDate())
                    + ". Items stay checked out.", Badge.Tone.POSITIVE);
        } else if (extension) {
            examinationPage.showNotice("Extension refused. Damage or loss closed " + loan.getLoanId() + ".",
                    Badge.Tone.INFO);
        } else {
            examinationPage.showNotice("Return complete. " + loan.getLoanId() + " is closed.", Badge.Tone.POSITIVE);
        }
    }

    public void openLoanHistory(String assetId) {
        if (!admin.hasPermission(Permission.VIEW_LOAN_HISTORY)) {
            return;
        }
        List<Loan> loans = loanController.getLoanHistory(session, assetId);
        LocalDate today = LocalDate.now();
        Loan current = loans.stream().filter(loan -> loan.getStatus() != LoanStatus.CLOSED).findFirst().orElse(null);

        FormDialog dialog = new FormDialog(this, "Holder and loan history", "Close");
        dialog.hideCancel();
        dialog.addReadOnly("Asset ID", assetId);
        dialog.addReadOnly("Current holder", current == null
                ? "Not checked out"
                : current.getBorrower().getName() + " · " + Labels.role(current.getBorrower()));
        dialog.addRecords("Loan history", loans.stream()
                .map(loan -> Theme.recordRow(loan.getBorrower().getName() + " · " + Labels.date(loan.getCheckedOutOn()),
                        loan.getLoanId(), new Badge(Labels.loanStatus(loan, today))))
                .toList(), "This item has never been checked out.");
        dialog.open();
    }

    public void openInventory() {
        inventoryPage.clearNotice();
        List<EquipmentModel> models = itemController.searchEquipment(session, "").stream().map(CatalogEntry::model).toList();
        inventoryPage.setInventory(itemController.getInventory(session), models);
        showPage(INVENTORY);
    }

    public void addEquipmentModel(ItemType type, String name, String category) {
        boolean saved = itemController.addEquipmentModel(session, type, name, category);
        openInventory();
        inventoryPage.showNotice(saved
                ? "Model added. Register units to make " + name + " available."
                : "Model name already in use or save failed.", saved ? Badge.Tone.POSITIVE : Badge.Tone.NEGATIVE);
    }

    public void registerUnit(EquipmentModel model, String assetId) {
        boolean saved = itemController.registerUnit(session, model, assetId);
        openInventory();
        inventoryPage.showNotice(saved
                ? assetId + " registered as Available."
                : "Asset ID " + assetId + " is already in use, or the unit could not be saved.",
                saved ? Badge.Tone.POSITIVE : Badge.Tone.NEGATIVE);
    }

    public void setDeviceAccessories(Device device, Set<Accessory> accessories) {
        boolean saved = itemController.setDeviceAccessories(session, device, accessories);
        openInventory();
        inventoryPage.showNotice(saved
                ? "Accessory bundle saved for " + device.getAssetId() + "."
                : "The accessory bundle could not be saved. Nothing changed.",
                saved ? Badge.Tone.POSITIVE : Badge.Tone.NEGATIVE);
    }

    public void setStatus(Item item, ItemStatus status) {
        boolean saved = itemController.updateStatus(session, item, status);
        openInventory();
        if (!saved) {
            inventoryPage.showNotice("The status could not be changed. Nothing changed.", Badge.Tone.NEGATIVE);
        } else if (status == ItemStatus.RETIRED) {
            inventoryPage.showNotice(item.getAssetId() + " retired. Future checkouts are blocked.", Badge.Tone.INFO);
        } else {
            inventoryPage.showNotice(item.getAssetId() + " is now " + Labels.itemStatus(status).text() + ".",
                    Badge.Tone.POSITIVE);
        }
    }

    public void openAccounts() {
        if (savingAccount || !admin.hasPermission(Permission.MANAGE_ACCOUNTS)) {
            return;
        }
        accountsPage.clearNotice();
        accountsPage.setAccounts(accountController.getAccounts(session));
        showPage(ACCOUNTS);
    }

    public void addAccount(AccountType type, String netId, String name) {
        runAccountChange(() -> accountController.createAccount(session, type, netId, name), result -> {
            if (result.status() == AccountCreationResult.Status.CREATED) {
                accountsPage.showNotice("Account added for " + name.strip() + ".", Badge.Tone.POSITIVE);
                accountsPage.showSetupCode(name.strip(), result.setupCode());
                return;
            }
            String message = switch (result.status()) {
                case INVALID_DETAILS -> "Enter a full name and a NetID that contains only letters and numbers.";
                case DUPLICATE_NET_ID -> "That NetID is already in use.";
                case FORBIDDEN -> "Your session does not allow account management.";
                case SAVE_FAILED -> "The account could not be saved. Try again.";
                case CREATED -> throw new IllegalStateException("Expected an account creation failure");
            };
            accountsPage.showNotice(message, Badge.Tone.NEGATIVE);
        });
    }

    public void deactivate(Account account) {
        runAccountChange(() -> accountController.deactivateAccount(session, account), saved -> accountsPage.showNotice(saved
                ? account.getName() + " deactivated. Requests and loans stay on file."
                : "The account could not be deactivated.", saved ? Badge.Tone.INFO : Badge.Tone.NEGATIVE));
    }

    private <T> void runAccountChange(Supplier<T> work, Consumer<T> onSuccess) {
        if (savingAccount || !admin.hasPermission(Permission.MANAGE_ACCOUNTS)) {
            return;
        }
        // Keep the workspace open so a successful creation can deliver its one-time code.
        savingAccount = true;
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        accountsPage.setSaving(true);
        accountsPage.showNotice("Saving account changes…", Badge.Tone.INFO);
        SwingTask.start(work, result -> {
            finishAccountChange();
            onSuccess.accept(result);
        }, () -> {
            finishAccountChange();
            accountsPage.showNotice("The account change could not be completed. Try again.", Badge.Tone.NEGATIVE);
        });
    }

    private void finishAccountChange() {
        savingAccount = false;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        accountsPage.setSaving(false);
        accountsPage.setAccounts(accountController.getAccounts(session));
    }

    public void signOut() {
        if (savingAccount) {
            return;
        }
        authenticationController.signOut();
        dispose();
        onSignOut.run();
    }

    void openCheckout(CheckoutRequest request) {
        Set<Accessory> bundle = loanController.getBundledAccessories(session, request);
        Item unit = request.getAssignedUnit();

        FormDialog dialog = new FormDialog(this, "Process checkout", "Confirm checkout");
        dialog.addReadOnly("Borrower", request.getBorrower().getName() + " · " + Labels.role(request.getBorrower()));
        dialog.addReadOnly("Primary unit", request.getModel().getName() + " · " + Labels.assetId(unit));
        Map<JCheckBox, Accessory> choices = new LinkedHashMap<>();
        if (bundle.isEmpty()) {
            dialog.addReadOnly("Accessories", "No fixed accessories for this unit");
        } else {
            JPanel list = new JPanel(new GridLayout(0, 1, 0, 6));
            list.setOpaque(false);
            for (Accessory accessory : bundle) {
                boolean available = accessory.getStatus() == ItemStatus.AVAILABLE;
                JCheckBox box = new JCheckBox(accessory.getModel().getName() + "  ·  " + accessory.getAssetId()
                        + (available ? "" : "  (" + Labels.itemStatus(accessory.getStatus()).text() + ")"));
                box.setFont(Theme.body());
                box.setOpaque(false);
                box.setSelected(available);
                box.setEnabled(available);
                choices.put(box, accessory);
                list.add(box);
            }
            dialog.addField("Checkout contents", list);
            dialog.addNote("Clear an accessory to lend the device without it.", Badge.Tone.INFO);
        }
        if (dialog.open()) {
            Set<Accessory> selected = new LinkedHashSet<>();
            choices.forEach((box, accessory) -> {
                if (box.isSelected()) {
                    selected.add(accessory);
                }
            });
            checkOut(request, selected);
        }
    }

    private void showPage(String page) {
        cards.show(pages, page);
        sidebar.select(page);
    }
}
