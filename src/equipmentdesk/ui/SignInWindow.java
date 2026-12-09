package equipmentdesk.ui;

import equipmentdesk.controller.AuthenticationController;
import equipmentdesk.domain.Session;

import javax.swing.*;
import java.awt.*;
import java.util.function.Consumer;

public class SignInWindow extends JFrame {
    private static final int TEXT_WIDTH = 346;

    private final AuthenticationController authenticationController;
    private final Consumer<Session> onSignedIn;
    private final JPanel formArea = new JPanel(new GridBagLayout());
    private final JComponent signInForm;
    private final JComponent setupForm;

    private final JTextField netIdField = Theme.textField();
    private final JPasswordField passwordField = Theme.passwordField();
    private final NoteBox signInMessage = new NoteBox("", Badge.Tone.NEGATIVE, TEXT_WIDTH);
    private final JButton signInButton = Theme.primaryButton("Sign in");

    private final JTextField setupNetIdField = Theme.textField();
    private final JTextField setupCodeField = Theme.textField();
    private final JPasswordField newPasswordField = Theme.passwordField();
    private final JPasswordField confirmationField = Theme.passwordField();
    private final NoteBox setupMessage = new NoteBox("", Badge.Tone.NEGATIVE, TEXT_WIDTH);
    private final JButton setPasswordButton = Theme.primaryButton("Set password");

    public SignInWindow(AuthenticationController authenticationController, Consumer<Session> onSignedIn) {
        super("Equipment Desk");
        this.authenticationController = authenticationController;
        this.onSignedIn = onSignedIn;

        netIdField.setFont(Theme.mono(13f));
        setupNetIdField.setFont(Theme.mono(13f));
        setupCodeField.setFont(Theme.mono(13f));
        signInButton.addActionListener(event ->
                submitCredentials(netIdField.getText().trim(), new String(passwordField.getPassword())));
        setPasswordButton.addActionListener(event -> submitSetup(setupNetIdField.getText().trim(),
                setupCodeField.getText().trim(), new String(newPasswordField.getPassword()),
                new String(confirmationField.getPassword())));

        signInForm = signInForm();
        setupForm = setupForm();

        JPanel brandPanel = new JPanel(new GridBagLayout());
        brandPanel.setBackground(Theme.NAV_BACKGROUND);
        brandPanel.setPreferredSize(new Dimension(360, 0));
        brandPanel.add(Sidebar.brand(44, 19f));

        formArea.setBackground(Theme.WORKSPACE);

        JPanel content = new JPanel(new BorderLayout());
        content.add(brandPanel, BorderLayout.WEST);
        content.add(formArea, BorderLayout.CENTER);
        Theme.setUpWindow(this, content);
        showForm(signInForm);
    }

    public void submitCredentials(String netId, String password) {
        Session session = authenticationController.signIn(netId, password);
        if (session == null) {
            showMessage(signInMessage, "Sign-in failed. Check your NetID and password, or ask the equipment desk"
                    + " to confirm that your account is active.", Badge.Tone.NEGATIVE);
            return;
        }
        dispose();
        onSignedIn.accept(session);
    }

    public void submitSetup(String netId, String code, String password, String confirmation) {
        if (!password.equals(confirmation)) {
            showMessage(setupMessage, "Passwords do not match.", Badge.Tone.NEGATIVE);
            return;
        }
        if (!authenticationController.setUpPassword(netId, code, password)) {
            showMessage(setupMessage, "Setup code is invalid or has already been used.", Badge.Tone.NEGATIVE);
            return;
        }
        netIdField.setText(netId);
        passwordField.setText("");
        showForm(signInForm);
        showMessage(signInMessage, "Password set. Sign in with your new password.", Badge.Tone.POSITIVE);
    }

    private JComponent signInForm() {
        JPanel form = formCard("Sign in");
        addField(form, "NetID", netIdField);
        addField(form, "Password", passwordField);
        form.add(Theme.fullWidth(signInMessage));
        form.add(Box.createVerticalStrut(10));
        JButton setUp = Theme.secondaryButton("Set up password");
        setUp.addActionListener(event -> showForm(setupForm));
        addButtons(form, signInButton, setUp);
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
        JButton back = Theme.secondaryButton("Back to sign in");
        back.addActionListener(event -> showForm(signInForm));
        addButtons(form, setPasswordButton, back);
        return form;
    }

    private void showForm(JComponent form) {
        signInMessage.setVisible(false);
        setupMessage.setVisible(false);
        formArea.removeAll();
        formArea.add(form);
        formArea.revalidate();
        formArea.repaint();
        getRootPane().setDefaultButton(form == signInForm ? signInButton : setPasswordButton);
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

    private static void addButtons(JPanel form, JButton primary, JButton secondary) {
        primary.setHorizontalAlignment(SwingConstants.LEFT);
        secondary.setHorizontalAlignment(SwingConstants.LEFT);
        form.add(Theme.fullWidth(primary));
        form.add(Box.createVerticalStrut(8));
        form.add(Theme.fullWidth(secondary));
    }
}
