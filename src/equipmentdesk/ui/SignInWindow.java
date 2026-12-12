package equipmentdesk.ui;

import equipmentdesk.controller.AuthenticationController;
import equipmentdesk.controller.AuthenticationController.SetupResult;
import equipmentdesk.domain.Session;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

public class SignInWindow extends JFrame {
    private static final int TEXT_WIDTH = 346;
    private static final String PASSWORD_LENGTH = "Use " + AuthenticationController.MIN_PASSWORD_LENGTH + " to "
            + AuthenticationController.MAX_PASSWORD_LENGTH + " characters for your password.";

    private final AuthenticationController authenticationController;
    private final Consumer<Session> onSignedIn;
    private final JPanel formArea = new JPanel(new GridBagLayout());
    private final JComponent signInForm;
    private final JComponent setupForm;
    private final JComponent initialStaffForm;
    private boolean busy;

    private final JTextField netIdField = Theme.textField();
    private final JPasswordField passwordField = Theme.passwordField();
    private final NoteBox signInMessage = new NoteBox("", Badge.Tone.NEGATIVE, TEXT_WIDTH);
    private final JButton signInButton = Theme.primaryButton("Sign in");
    private final JButton showSetupButton = Theme.secondaryButton("Set up password");

    private final JTextField setupNetIdField = Theme.textField();
    private final JPasswordField setupCodeField = Theme.passwordField();
    private final JPasswordField newPasswordField = Theme.passwordField();
    private final JPasswordField confirmationField = Theme.passwordField();
    private final NoteBox setupMessage = new NoteBox("", Badge.Tone.NEGATIVE, TEXT_WIDTH);
    private final JButton setPasswordButton = Theme.primaryButton("Set password");
    private final JButton backButton = Theme.secondaryButton("Back to sign in");

    private final JTextField initialNetIdField = Theme.textField();
    private final JTextField initialNameField = Theme.textField();
    private final JPasswordField initialPasswordField = Theme.passwordField();
    private final JPasswordField initialConfirmationField = Theme.passwordField();
    private final NoteBox initialMessage = new NoteBox("", Badge.Tone.NEGATIVE, TEXT_WIDTH);
    private final JButton initialStaffButton = Theme.primaryButton("Create Staff account");

    public SignInWindow(AuthenticationController authenticationController, Consumer<Session> onSignedIn) {
        super("Equipment Desk");
        this.authenticationController = authenticationController;
        this.onSignedIn = onSignedIn;

        signInForm = signInForm();
        setupForm = setupForm();
        initialStaffForm = initialStaffForm();

        netIdField.setFont(Theme.mono(13f));
        setupNetIdField.setFont(Theme.mono(13f));
        setupCodeField.setFont(Theme.mono(13f));
        initialNetIdField.setFont(Theme.mono(13f));
        signInButton.addActionListener(event -> submitCredentials());
        showSetupButton.addActionListener(event -> {
            passwordField.setText("");
            setupNetIdField.setText(netIdField.getText());
            showForm(setupForm, setPasswordButton);
            setupNetIdField.requestFocusInWindow();
        });
        setPasswordButton.addActionListener(event -> submitSetup());
        backButton.addActionListener(event -> {
            clearSetupFields();
            showForm(signInForm, signInButton);
            netIdField.requestFocusInWindow();
        });
        initialStaffButton.addActionListener(event -> submitInitialStaff());

        JPanel brandPanel = new JPanel(new GridBagLayout());
        brandPanel.setBackground(Theme.NAV_BACKGROUND);
        brandPanel.setPreferredSize(new Dimension(360, 0));
        brandPanel.add(Sidebar.brand(44, 19f));

        formArea.setBackground(Theme.WORKSPACE);

        JPanel content = new JPanel(new BorderLayout());
        content.add(brandPanel, BorderLayout.WEST);
        content.add(formArea, BorderLayout.CENTER);
        Theme.setUpWindow(this, content);
        if (authenticationController.needsInitialStaff()) {
            showForm(initialStaffForm, initialStaffButton);
        } else {
            showForm(signInForm, signInButton);
        }
    }

    private void submitCredentials() {
        if (busy) {
            return;
        }
        String netId = netIdField.getText();
        char[] password = takePassword(passwordField);
        setBusy(true);
        SwingTask.start(() -> authenticationController.signIn(netId, password), session -> {
            setBusy(false);
            if (session == null) {
                showMessage(signInMessage, "Sign-in failed. Check your NetID and password, or ask the equipment desk"
                        + " to confirm that your account is active.", Badge.Tone.NEGATIVE);
                passwordField.requestFocusInWindow();
            } else {
                dispose();
                onSignedIn.accept(session);
            }
        }, () -> showOperationFailure(signInMessage, "Sign-in is unavailable. Try again."));
    }

    private void submitSetup() {
        if (busy) {
            return;
        }
        char[] password = confirmedPassword(newPasswordField, confirmationField, setupMessage);
        if (password == null) {
            return;
        }
        String netId = setupNetIdField.getText();
        char[] code = setupCodeField.getPassword();
        setBusy(true);
        SwingTask.start(() -> authenticationController.setUpPassword(netId, code, password), result -> {
            setBusy(false);
            if (result == SetupResult.SUCCESS) {
                clearSetupFields();
                returnToSignIn(netId, "Password set. Sign in with your new password.");
            } else {
                showMessage(setupMessage, setupError(result), Badge.Tone.NEGATIVE);
            }
        }, () -> showOperationFailure(setupMessage, "Password setup is unavailable. Try again."));
    }

    private void submitInitialStaff() {
        if (busy) {
            return;
        }
        char[] password = confirmedPassword(initialPasswordField, initialConfirmationField, initialMessage);
        if (password == null) {
            return;
        }
        String netId = initialNetIdField.getText();
        String name = initialNameField.getText();
        setBusy(true);
        SwingTask.start(() -> authenticationController.createInitialStaff(netId, name, password), result -> {
            setBusy(false);
            if (result == SetupResult.SUCCESS) {
                returnToSignIn(netId, "Staff account created. Sign in to continue.");
            } else {
                showMessage(initialMessage, setupError(result), Badge.Tone.NEGATIVE);
            }
        }, () -> showOperationFailure(initialMessage, "Staff setup is unavailable. Try again."));
    }

    private void returnToSignIn(String netId, String message) {
        netIdField.setText(netId.strip());
        showForm(signInForm, signInButton);
        showMessage(signInMessage, message, Badge.Tone.POSITIVE);
        passwordField.requestFocusInWindow();
    }

    private static String setupError(SetupResult result) {
        return switch (result) {
            case INVALID_SETUP -> "Password setup is unavailable. Check your NetID and setup code.";
            case INVALID_DETAILS -> "Enter a full name and a NetID that contains only letters and numbers.";
            case INVALID_PASSWORD -> PASSWORD_LENGTH;
            case SAVE_FAILED -> "The account changes could not be saved. Try again.";
            case SUCCESS -> throw new IllegalArgumentException("Expected a setup failure");
        };
    }

    private char[] confirmedPassword(JPasswordField field, JPasswordField confirmationField, NoteBox message) {
        char[] password = takePassword(field);
        char[] confirmation = takePassword(confirmationField);
        boolean matches = Arrays.equals(password, confirmation);
        Arrays.fill(confirmation, '\0');
        if (matches) {
            return password;
        }
        Arrays.fill(password, '\0');
        showMessage(message, "Passwords do not match.", Badge.Tone.NEGATIVE);
        field.requestFocusInWindow();
        return null;
    }

    private static char[] takePassword(JPasswordField field) {
        // Clear the field as soon as the operation takes ownership of the password buffer.
        char[] value = field.getPassword();
        field.setText("");
        return value;
    }

    private void clearSetupFields() {
        setupCodeField.setText("");
        newPasswordField.setText("");
        confirmationField.setText("");
    }

    private void setBusy(boolean busy) {
        this.busy = busy;
        for (JButton button : List.of(signInButton, showSetupButton, setPasswordButton, backButton, initialStaffButton)) {
            button.setEnabled(!busy);
        }
        for (JTextField field : List.of(netIdField, passwordField, setupNetIdField, setupCodeField, newPasswordField,
                confirmationField, initialNetIdField, initialNameField, initialPasswordField, initialConfirmationField)) {
            field.setEditable(!busy);
        }
        setDefaultCloseOperation(busy ? WindowConstants.DO_NOTHING_ON_CLOSE : WindowConstants.EXIT_ON_CLOSE);
    }

    private void showOperationFailure(NoteBox box, String message) {
        setBusy(false);
        showMessage(box, message, Badge.Tone.NEGATIVE);
    }

    private JComponent signInForm() {
        JPanel form = formCard("Sign in");
        addField(form, "NetID", netIdField);
        addField(form, "Password", passwordField);
        form.add(Theme.fullWidth(signInMessage));
        form.add(Box.createVerticalStrut(10));
        addButton(form, signInButton);
        form.add(Box.createVerticalStrut(8));
        addButton(form, showSetupButton);
        return form;
    }

    private JComponent setupForm() {
        JPanel form = formCard("Set up password");
        addField(form, "NetID", setupNetIdField);
        addField(form, "Setup code", setupCodeField);
        addField(form, "New password", newPasswordField);
        addField(form, "Confirm password", confirmationField);
        form.add(Theme.fullWidth(setupMessage));
        form.add(Box.createVerticalStrut(10));
        addButton(form, setPasswordButton);
        form.add(Box.createVerticalStrut(8));
        addButton(form, backButton);
        return form;
    }

    private JComponent initialStaffForm() {
        JPanel form = formCard("Create the first Staff account");
        addField(form, "NetID", initialNetIdField);
        addField(form, "Full name", initialNameField);
        addField(form, "Password", initialPasswordField);
        addField(form, "Confirm password", initialConfirmationField);
        form.add(Theme.fullWidth(initialMessage));
        form.add(Box.createVerticalStrut(10));
        addButton(form, initialStaffButton);
        return form;
    }

    private void showForm(JComponent form, JButton defaultButton) {
        signInMessage.setVisible(false);
        setupMessage.setVisible(false);
        initialMessage.setVisible(false);
        formArea.removeAll();
        formArea.add(form);
        formArea.revalidate();
        formArea.repaint();
        getRootPane().setDefaultButton(defaultButton);
    }

    private void showMessage(NoteBox box, String text, Badge.Tone tone) {
        box.setMessage(text, tone);
        box.setVisible(true);
        formArea.revalidate();
    }

    private static JPanel formCard(String title) {
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        Theme.styleCard(form, new Insets(30, 32, 32, 32));
        form.add(Theme.leftAligned(Theme.text(title, Theme.title(), Theme.TEXT_PRIMARY)));
        form.add(Box.createVerticalStrut(20));
        form.add(Theme.leftAligned((JComponent) Box.createRigidArea(new Dimension(TEXT_WIDTH + 28, 0))));
        return form;
    }

    private static void addField(JPanel form, String label, JComponent field) {
        form.add(Theme.leftAligned(Theme.text(label, Theme.label(), Theme.TEXT_PRIMARY)));
        form.add(Box.createVerticalStrut(6));
        form.add(Theme.fullWidth(field));
        form.add(Box.createVerticalStrut(16));
    }

    private static void addButton(JPanel form, JButton button) {
        button.setHorizontalAlignment(SwingConstants.LEFT);
        form.add(Theme.fullWidth(button));
    }
}
