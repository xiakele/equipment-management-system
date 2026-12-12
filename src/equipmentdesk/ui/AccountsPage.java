package equipmentdesk.ui;

import equipmentdesk.domain.Account;
import equipmentdesk.domain.AccountType;
import equipmentdesk.domain.Borrower;

import javax.swing.*;
import java.util.List;
import java.util.Locale;

final class AccountsPage extends PageLayout {
    private final AdminWindow window;
    private final Account currentAccount;
    private final JTextField searchField = Theme.searchField("Search by name or NetID");
    private final JButton addAccount = Theme.primaryButton("Add account");
    private final RecordTable<Account> directory = new RecordTable<>("Directory", "account", "accounts");
    private final DetailCard detail = new DetailCard();
    private List<Account> accounts = List.of();
    private boolean saving;

    AccountsPage(AdminWindow window, Account currentAccount) {
        super("Accounts");
        this.window = window;
        this.currentAccount = currentAccount;
        addAccount.addActionListener(event -> showAddAccount());
        addHeaderAction(addAccount);
        Theme.onTextChange(searchField, this::applySearch);

        directory.addTitleColumn("Name / NetID", Account::getName, Account::getNetId);
        directory.addTextColumn("Role", Labels::role);
        directory.addTextColumn("Access", Labels::access);
        directory.addBadgeColumn("Status", Labels::accountStatus);
        directory.setEmptyText("No accounts match this search.");
        directory.onSelect(this::showDetail);
        setToolbar(searchField);
        setList(directory);
        setDetail(detail);
    }

    void setAccounts(List<Account> accounts) {
        this.accounts = accounts;
        applySearch();
    }

    void setSaving(boolean saving) {
        // Keep create and deactivate unavailable while a directory change is being committed.
        this.saving = saving;
        addAccount.setEnabled(!saving);
        showDetail(directory.getSelected());
    }

    void showSetupCode(String name, String setupCode) {
        FormDialog dialog = new FormDialog(window, "Account added", "Done");
        dialog.hideCancel();
        dialog.addReadOnly("Setup code", Theme.text(setupCode, Theme.mono(22f), Theme.PRIMARY));
        dialog.addNote("Share this code directly with " + name + ". It is shown once and can't be recovered.",
                Badge.Tone.PENDING);
        dialog.open();
    }

    private void applySearch() {
        String keyword = searchField.getText().trim().toLowerCase(Locale.ROOT);
        directory.setRows(accounts.stream()
                .filter(account -> account.getName().toLowerCase(Locale.ROOT).contains(keyword)
                        || account.getNetId().toLowerCase(Locale.ROOT).contains(keyword))
                .toList());
    }

    private void showDetail(Account account) {
        if (account == null) {
            detail.showEmpty("Select an account to see its details.");
            return;
        }
        detail.reset();
        detail.header(Labels.eyebrow(account.getNetId(), account instanceof Borrower ? "Borrower" : "Admin"),
                account.getName(), Labels.accountStatus(account));
        detail.field("Email", account.getEmail());
        detail.field("Account type", Labels.role(account));
        detail.field("Workspace", Labels.workspace(account));
        if (account == currentAccount) {
            detail.note("You're signed in with this account.", Badge.Tone.MUTED);
        }
        JButton deactivate = Theme.destructiveButton("Deactivate account");
        deactivate.setEnabled(!saving && account.isActive() && account != currentAccount);
        deactivate.addActionListener(event -> confirmDeactivation(account));
        detail.actions(deactivate);
        detail.done();
    }

    private void showAddAccount() {
        FormDialog dialog = new FormDialog(window, "Add account", "Create account");
        JComboBox<AccountType> type = dialog.addField("Account type", new JComboBox<>(AccountType.values()));
        type.setRenderer(Theme.listRenderer(value -> Labels.accountType((AccountType) value)));
        JTextField netId = dialog.addField("NetID", Theme.textField());
        netId.setFont(Theme.mono(13f));
        JTextField name = dialog.addField("Full name", Theme.textField());
        dialog.addNote("The email address is derived from the NetID. A one-time setup code is shown after"
                + " the account is created.", Badge.Tone.INFO);
        dialog.setValidator(() -> Account.normalizeNetId(netId.getText()) == null || name.getText().isBlank()
                ? "Enter a full name and a NetID that contains only letters and numbers."
                : null);
        if (dialog.open()) {
            window.addAccount((AccountType) type.getSelectedItem(), netId.getText(), name.getText());
        }
    }

    private void confirmDeactivation(Account account) {
        FormDialog dialog = new FormDialog(window, "Deactivate account", "Deactivate account");
        dialog.useDestructiveConfirm();
        dialog.addReadOnly("Account", account.getName() + " · " + account.getNetId());
        dialog.addNote("Access ends. Requests and loans stay on file.", Badge.Tone.NEGATIVE);
        if (dialog.open()) {
            window.deactivate(account);
        }
    }
}
