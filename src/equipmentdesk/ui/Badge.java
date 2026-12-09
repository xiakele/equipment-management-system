package equipmentdesk.ui;

import javax.swing.*;
import java.awt.*;

final class Badge extends JComponent {
    enum Tone {
        POSITIVE(0x225e43, 0xe4f2e8),
        PENDING(0x744813, 0xfff0d6),
        INFO(0x2a5268, 0xe6f0f6),
        NEGATIVE(0x8e3433, 0xf9e7e4),
        MUTED(0x55625b, 0xefeee9);

        final Color text;
        final Color surface;

        Tone(int text, int surface) {
            this.text = new Color(text);
            this.surface = new Color(surface);
        }
    }

    record Status(String text, Tone tone) {
    }

    private static final int HEIGHT = 24;
    private Status status;

    Badge(Status status) {
        setFont(Theme.small());
        setStatus(status);
    }

    void setStatus(Status status) {
        this.status = status;
        revalidate();
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        if (status == null) {
            return new Dimension(0, HEIGHT);
        }
        int textWidth = getFontMetrics(getFont()).stringWidth(status.text());
        return new Dimension(textWidth + 32, HEIGHT);
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }

    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        if (status == null) {
            return;
        }
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int top = (getHeight() - HEIGHT) / 2;
        g.setColor(status.tone().surface);
        g.fillRoundRect(0, top, getWidth(), HEIGHT, HEIGHT, HEIGHT);
        g.setColor(status.tone().text);
        g.fillOval(10, top + HEIGHT / 2 - 3, 6, 6);
        FontMetrics metrics = g.getFontMetrics(getFont());
        g.setFont(getFont());
        g.drawString(status.text(), 22, top + (HEIGHT + metrics.getAscent() - metrics.getDescent()) / 2);
        g.dispose();
    }
}
