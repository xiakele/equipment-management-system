package equipmentdesk.ui;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

final class DetailCard extends JPanel {
    private static final int WIDTH = 326;
    private static final int TEXT_WIDTH = WIDTH - 44;

    private JPanel section;

    DetailCard() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        Theme.styleCard(this, new Insets(1, 1, 1, 1));
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(WIDTH, super.getPreferredSize().height);
    }

    void reset() {
        removeAll();
        section = null;
    }

    void header(String eyebrow, String title, Badge.Status status) {
        JPanel header = new SubtleHeader();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(new EmptyBorder(20, 20, 20, 20));
        header.add(Theme.leftAligned(Theme.text(eyebrow, Theme.mono(12f), Theme.TEXT_SECONDARY)));
        header.add(Box.createVerticalStrut(10));
        header.add(Theme.leftAligned(Theme.wrapped(title, Theme.title(), Theme.TEXT_PRIMARY, TEXT_WIDTH)));
        header.add(Box.createVerticalStrut(10));
        header.add(Theme.leftAligned(new Badge(status)));
        add(Theme.fullWidth(header));
    }

    void field(String label, String value) {
        section().add(Theme.fullWidth(fieldPanel(label, value)));
        section().add(Box.createVerticalStrut(14));
    }

    void fieldPair(String firstLabel, String firstValue, String secondLabel, String secondValue) {
        JPanel pair = new JPanel(new GridLayout(1, 2, 16, 0));
        pair.setOpaque(false);
        pair.add(fieldPanel(firstLabel, firstValue));
        pair.add(fieldPanel(secondLabel, secondValue));
        section().add(Theme.fullWidth(pair));
        section().add(Box.createVerticalStrut(14));
    }

    void subheading(String text) {
        JLabel label = Theme.text(text, Theme.label(), Theme.TEXT_PRIMARY);
        label.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, Theme.BORDER), new EmptyBorder(0, 0, 8, 0)));
        section().add(Theme.fullWidth(label));
        section().add(Box.createVerticalStrut(10));
    }

    void itemRow(String name, String code, JComponent trailing) {
        section().add(Theme.fullWidth(Theme.recordRow(name, code, trailing)));
        section().add(Box.createVerticalStrut(10));
    }

    void text(String text) {
        section().add(Theme.leftAligned(Theme.wrapped(text, Theme.meta(), Theme.TEXT_MUTED, TEXT_WIDTH)));
        section().add(Box.createVerticalStrut(10));
    }

    void note(String text, Badge.Tone tone) {
        section().add(Theme.fullWidth(new NoteBox(text, tone, TEXT_WIDTH - 28)));
        section().add(Box.createVerticalStrut(4));
    }

    void actions(JButton... buttons) {
        startSection();
        for (int index = 0; index < buttons.length; index++) {
            if (index > 0) {
                section.add(Box.createVerticalStrut(10));
            }
            section.add(Theme.leftAligned(buttons[index]));
        }
    }

    void showEmpty(String message) {
        reset();
        text(message);
        done();
    }

    void done() {
        revalidate();
        repaint();
    }

    private JPanel section() {
        if (section == null) {
            startSection();
        }
        return section;
    }

    private void startSection() {
        section = new JPanel();
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setOpaque(false);
        section.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        EmptyBorder padding = new EmptyBorder(18, 20, 16, 20);
        section.setBorder(getComponentCount() == 0
                ? padding
                : new CompoundBorder(new MatteBorder(1, 0, 0, 0, Theme.BORDER), padding));
        add(Theme.leftAligned(section));
    }

    private static JPanel fieldPanel(String label, String value) {
        JPanel field = new JPanel(new GridLayout(2, 1, 0, 3));
        field.setOpaque(false);
        field.add(Theme.text(label, Theme.meta(), Theme.TEXT_MUTED));
        field.add(Theme.text(value, Theme.label(), Theme.TEXT_PRIMARY));
        return field;
    }

    private static final class SubtleHeader extends JPanel {
        SubtleHeader() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Area shape = new Area(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight() + 11, 11, 11));
            shape.intersect(new Area(new Rectangle2D.Float(0, 0, getWidth(), getHeight())));
            g.setColor(Theme.SUBTLE_PANEL);
            g.fill(shape);
            g.dispose();
        }
    }
}
