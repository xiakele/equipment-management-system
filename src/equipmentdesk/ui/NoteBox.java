package equipmentdesk.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

final class NoteBox extends JPanel {
    private final int textWidth;
    private final JTextArea message;
    private Badge.Tone tone;

    NoteBox(String text, Badge.Tone tone, int textWidth) {
        super(new BorderLayout(12, 0));
        this.textWidth = textWidth;
        this.message = Theme.wrapped(text, Theme.label(), tone.text, textWidth);
        setOpaque(false);
        setBorder(new EmptyBorder(11, 14, 11, 14));
        add(message, BorderLayout.CENTER);
        setMessage(text, tone);
    }

    void setMessage(String text, Badge.Tone tone) {
        this.tone = tone;
        Theme.setWrappedText(message, text, textWidth);
        message.setForeground(tone.text);
        revalidate();
        repaint();
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(tone.surface);
        g.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
        g.dispose();
    }
}
