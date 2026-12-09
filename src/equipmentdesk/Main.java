package equipmentdesk;

import equipmentdesk.controller.AccountController;
import equipmentdesk.controller.AuthenticationController;
import equipmentdesk.controller.ItemController;
import equipmentdesk.controller.LoanController;
import equipmentdesk.controller.RequestController;
import equipmentdesk.domain.Borrower;
import equipmentdesk.domain.Session;
import equipmentdesk.storage.AppData;
import equipmentdesk.storage.DataStore;
import equipmentdesk.ui.AdminWindow;
import equipmentdesk.ui.BorrowerWindow;
import equipmentdesk.ui.SignInWindow;
import equipmentdesk.ui.Theme;

import javax.swing.*;

public final class Main {
    private final AuthenticationController authenticationController;
    private final ItemController itemController;
    private final RequestController requestController;
    private final LoanController loanController;
    private final AccountController accountController;

    private Main(AppData appData, DataStore dataStore) {
        authenticationController = new AuthenticationController(appData, dataStore);
        itemController = new ItemController(appData, dataStore);
        requestController = new RequestController(appData, dataStore);
        loanController = new LoanController(appData, dataStore);
        accountController = new AccountController(appData, dataStore);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            new Main(new AppData(), new DataStore()).showSignIn();
        });
    }

    private void showSignIn() {
        new SignInWindow(authenticationController, this::openWorkspace).setVisible(true);
    }

    private void openWorkspace(Session session) {
        JFrame workspace = session.getAccount() instanceof Borrower
                ? new BorrowerWindow(session, itemController, requestController, loanController,
                        authenticationController, this::showSignIn)
                : new AdminWindow(session, itemController, requestController, loanController, accountController,
                        authenticationController, this::showSignIn);
        workspace.setVisible(true);
    }
}
