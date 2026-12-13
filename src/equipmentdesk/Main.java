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
import java.io.IOException;
import java.nio.file.Path;

public final class Main {
    private final AuthenticationController authenticationController;
    private final ItemController itemController;
    private final RequestController requestController;
    private final LoanController loanController;
    private final AccountController accountController;

    private Main(AppData appData, DataStore dataStore) {
        authenticationController = new AuthenticationController(appData, dataStore);
        itemController = new ItemController(appData, dataStore, authenticationController);
        requestController = new RequestController(appData, dataStore, authenticationController);
        loanController = new LoanController(appData, dataStore, authenticationController);
        accountController = new AccountController(appData, dataStore, authenticationController);
    }

    public static void main(String[] args) {
        try {
            Path directory = Path.of(System.getProperty("user.home"), ".equipmentdesk");
            // Hold the store lock for the process lifetime, including time spent at sign-in.
            DataStore dataStore = new DataStore(directory);
            Main app = new Main(dataStore.load(), dataStore);
            SwingUtilities.invokeLater(() -> {
                Theme.install();
                app.showSignIn();
            });
        } catch (IOException | SecurityException exception) {
            SwingUtilities.invokeLater(() -> {
                Theme.install();
                JOptionPane.showMessageDialog(null, "Equipment Desk could not open its local data.\n"
                        + exception.getMessage(), "Equipment Desk", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            });
        }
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
