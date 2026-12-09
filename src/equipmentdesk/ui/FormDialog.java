package equipmentdesk.ui;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.function.Supplier;

final class FormDialog extends JDialog {
    private static final int WIDTH = 528;
    private static final int TEXT_WIDTH = WIDTH - 76;

    private final JPanel fields = new JPanel();
    private final NoteBox error = new NoteBox("", Badge.Tone.NEGATIVE, TEXT_WIDTH - 28);
    private final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
    private final JButton cancel = Theme.secondaryButton("Cancel");
    private JButton confirm;
    private Supplier<String> validator = () -> null;
    private boolean confirmed;

    FormDialog(Window owner, String title, String confirmText) {
        super(owner, title, ModalityType.APPLICATION_MODAL);
        JPanel content = new JPanel(new BorderLayout());
        content.setBackground(Theme.PANEL);
        content.setBorder(new EmptyBorder(22, 24, 20, 24));

        JLabel heading = Theme.text(title, Theme.title(), Theme.TEXT_PRIMARY);
        heading.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, Theme.BORDER), new EmptyBorder(0, 0, 16, 0)));
        fields.setLayout(new BoxLayout(fields, BoxLayout.Y_AXIS));
        fields.setOpaque(false);
        fields.setBorder(new EmptyBorder(18, 0, 6, 0));

        error.setVisible(false);
        buttons.setOpaque(false);
        buttons.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, Theme.BORDER), new EmptyBorder(16, 0, 0, 0)));
        cancel.addActionListener(event -> dispose());
        buttons.add(cancel);
        setConfirmButton(Theme.primaryButton(confirmText));

        JPanel south = new JPanel(new BorderLayout(0, 12));
        south.setOpaque(false);
        south.add(error, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.SOUTH);

        content.add(heading, BorderLayout.NORTH);
        content.add(fields, BorderLayout.CENTER);
        content.add(south, BorderLayout.SOUTH);
        setContentPane(content);
        setResizable(false);
        getRootPane().registerKeyboardAction(event -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    <C extends JComponent> C addField(String label, C component) {
        fields.add(Theme.fullWidth(Theme.text(label, Theme.label(), Theme.TEXT_PRIMARY)));
        fields.add(Box.createVerticalStrut(6));
        fields.add(Theme.fullWidth(component));
        fields.add(Box.createVerticalStrut(14));
        return component;
    }

    void addReadOnly(String label, String value) {
        addReadOnly(label, Theme.text(value, Theme.label(), Theme.TEXT_PRIMARY));
    }

    void addReadOnly(String label, JLabel value) {
        fields.add(Theme.fullWidth(Theme.text(label, Theme.small(), Theme.TEXT_MUTED)));
        fields.add(Box.createVerticalStrut(3));
        fields.add(Theme.fullWidth(value));
        fields.add(Box.createVerticalStrut(14));
    }

    void addRecords(String label, List<JPanel> rows, String emptyText) {
        JPanel list = new JPanel();
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setOpaque(false);
        for (JPanel row : rows) {
            list.add(Theme.fullWidth(row));
            list.add(Box.createVerticalStrut(10));
        }
        if (rows.isEmpty()) {
            list.add(Theme.leftAligned(Theme.text(emptyText, Theme.meta(), Theme.TEXT_MUTED)));
        }
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setPreferredSize(new Dimension(0, Math.min(list.getPreferredSize().height, 240)));
        addField(label, scroll);
    }

    void addNote(String text, Badge.Tone tone) {
        fields.add(Theme.fullWidth(new NoteBox(text, tone, TEXT_WIDTH - 28)));
        fields.add(Box.createVerticalStrut(12));
    }

    void useDestructiveConfirm() {
        setConfirmButton(Theme.destructiveButton(confirm.getText()));
    }

    void hideCancel() {
        cancel.setVisible(false);
    }

    void setConfirmEnabled(boolean enabled) {
        confirm.setEnabled(enabled);
    }

    void setValidator(Supplier<String> validator) {
        this.validator = validator;
    }

    boolean open() {
        pack();
        setSize(WIDTH, getHeight());
        setLocationRelativeTo(getOwner());
        setVisible(true);
        return confirmed;
    }

    private void setConfirmButton(JButton button) {
        if (confirm != null) {
            buttons.remove(confirm);
            button.setEnabled(confirm.isEnabled());
        }
        confirm = button;
        confirm.addActionListener(event -> submit());
        buttons.add(confirm);
        getRootPane().setDefaultButton(confirm);
    }

    private void submit() {
        String problem = validator.get();
        if (problem != null) {
            error.setMessage(problem, Badge.Tone.NEGATIVE);
            error.setVisible(true);
            pack();
            setSize(WIDTH, getHeight());
            return;
        }
        confirmed = true;
        dispose();
    }
}
