package equipmentdesk.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

class PageLayout extends JPanel {
    private final JPanel north = new JPanel();
    private final JPanel headerActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
    private final JPanel noticeSlot = new JPanel(new BorderLayout());
    private final NoteBox notice = new NoteBox("", Badge.Tone.INFO, 0);
    private final JPanel leftColumn = new JPanel(new BorderLayout(0, 16));
    private final JPanel body = new JPanel(new BorderLayout(24, 0));

    PageLayout(String title) {
        super(new BorderLayout());
        setBackground(Theme.WORKSPACE);
        setBorder(new EmptyBorder(28, 32, 32, 32));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(Theme.text(title, Theme.display(), Theme.TEXT_PRIMARY), BorderLayout.WEST);
        JPanel actionsHolder = new JPanel(new GridBagLayout());
        actionsHolder.setOpaque(false);
        headerActions.setOpaque(false);
        actionsHolder.add(headerActions);
        header.add(actionsHolder, BorderLayout.EAST);

        JButton dismiss = new JButton("×");
        dismiss.putClientProperty("JButton.buttonType", "toolBarButton");
        dismiss.setFont(Theme.emphasis());
        dismiss.addActionListener(event -> clearNotice());
        notice.add(dismiss, BorderLayout.EAST);
        noticeSlot.setOpaque(false);
        noticeSlot.setBorder(new EmptyBorder(0, 0, 16, 0));
        noticeSlot.add(notice);
        noticeSlot.setVisible(false);

        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        north.setOpaque(false);
        north.add(Theme.leftAligned(header));
        north.add(Box.createVerticalStrut(22));
        north.add(Theme.leftAligned(noticeSlot));

        leftColumn.setOpaque(false);
        body.setOpaque(false);
        body.add(leftColumn, BorderLayout.CENTER);
        add(north, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    void addHeaderAction(JButton button) {
        headerActions.add(button);
    }

    void setToolbar(JComponent toolbar) {
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.setBorder(new EmptyBorder(0, 0, 24, 0));
        holder.add(toolbar);
        north.add(Theme.leftAligned(holder));
    }

    void setMetrics(MetricCard... cards) {
        JPanel row = new JPanel(new GridLayout(1, 0, 16, 0));
        row.setOpaque(false);
        for (MetricCard card : cards) {
            row.add(card);
        }
        leftColumn.add(row, BorderLayout.NORTH);
    }

    void setList(JComponent list) {
        leftColumn.add(new TopAligned(list), BorderLayout.CENTER);
    }

    void setDetail(JComponent detail) {
        body.add(new TopAligned(detail), BorderLayout.EAST);
    }

    void showNotice(String text, Badge.Tone tone) {
        notice.setMessage(text, tone);
        noticeSlot.setVisible(true);
        revalidate();
    }

    void clearNotice() {
        noticeSlot.setVisible(false);
        revalidate();
    }

    private static final class TopAligned extends JPanel {
        TopAligned(JComponent child) {
            super(null);
            setOpaque(false);
            add(child);
        }

        @Override
        public void doLayout() {
            Component child = getComponent(0);
            child.setBounds(0, 0, getWidth(), Math.min(child.getPreferredSize().height, getHeight()));
        }

        @Override
        public Dimension getPreferredSize() {
            return getComponent(0).getPreferredSize();
        }
    }
}
