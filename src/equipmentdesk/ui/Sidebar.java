package equipmentdesk.ui;

import equipmentdesk.domain.Account;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashMap;
import java.util.Map;

final class Sidebar extends JPanel {
    private final JPanel navigation = new JPanel();
    private final Map<String, NavItem> items = new LinkedHashMap<>();

    Sidebar(Account account, Runnable onSignOut) {
        super(new BorderLayout());
        setBackground(Theme.NAV_BACKGROUND);
        setPreferredSize(new Dimension(224, 0));
        setBorder(new EmptyBorder(24, 18, 18, 18));
        navigation.setLayout(new BoxLayout(navigation, BoxLayout.Y_AXIS));
        navigation.setOpaque(false);
        navigation.add(Theme.leftAligned(brand(38, 17f)));
        navigation.add(Box.createVerticalStrut(28));
        add(navigation, BorderLayout.NORTH);
        add(accountChip(account, onSignOut), BorderLayout.SOUTH);
    }

    static JLabel brand(int markSize, float fontSize) {
        JLabel brand = Theme.text("Equipment Desk", Theme.label().deriveFont(fontSize), Color.WHITE);
        brand.setIcon(new BrandMark(markSize));
        brand.setIconTextGap(10);
        return brand;
    }

    void addSection(String title) {
        if (!items.isEmpty()) {
            JSeparator divider = new JSeparator();
            divider.setForeground(Theme.NAV_BORDER);
            navigation.add(Theme.fullWidth(divider));
            navigation.add(Box.createVerticalStrut(14));
        }
        JLabel label = Theme.text(title.toUpperCase(), Theme.tiny(), Theme.NAV_TEXT);
        label.setBorder(new EmptyBorder(0, 0, 8, 0));
        navigation.add(Theme.leftAligned(label));
    }

    void addItem(String label, Runnable action) {
        NavItem item = new NavItem(label, action);
        items.put(label, item);
        navigation.add(Theme.fullWidth(item));
        navigation.add(Box.createVerticalStrut(8));
    }

    void select(String label) {
        items.forEach((name, item) -> item.setSelected(name.equals(label)));
    }

    private JComponent accountChip(Account account, Runnable onSignOut) {
        JPanel chip = new JPanel(new BorderLayout(12, 0));
        chip.setOpaque(false);
        chip.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, Theme.NAV_BORDER), new EmptyBorder(18, 0, 0, 4)));
        chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JPanel text = new JPanel(new GridLayout(2, 1));
        text.setOpaque(false);
        text.add(Theme.text(account.getName(), Theme.label(), Color.WHITE));
        text.add(Theme.text(Labels.role(account), Theme.small(), Theme.NAV_TEXT));

        chip.add(new JLabel(new Avatar(Labels.initials(account.getName()))), BorderLayout.WEST);
        chip.add(text, BorderLayout.CENTER);
        chip.add(new JLabel(new ChevronIcon(ChevronIcon.Direction.UP, Theme.NAV_TEXT)), BorderLayout.EAST);

        JPopupMenu menu = new JPopupMenu();
        JMenuItem signOut = new JMenuItem("Sign out");
        signOut.addActionListener(event -> onSignOut.run());
        menu.add(signOut);
        chip.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                menu.show(chip, 0, -menu.getPreferredSize().height - 6);
            }
        });
        return chip;
    }

    private static final class NavItem extends JComponent {
        private final String label;
        private boolean selected;
        private boolean hovered;

        NavItem(String label, Runnable action) {
            this.label = label;
            setFont(Theme.body());
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent event) {
                    action.run();
                }

                @Override
                public void mouseEntered(MouseEvent event) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent event) {
                    hovered = false;
                    repaint();
                }
            });
        }

        void setSelected(boolean selected) {
            this.selected = selected;
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(188, 44);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (selected || hovered) {
                g.setColor(selected ? Theme.NAV_SELECTED : Theme.NAV_HOVER);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            }
            if (selected) {
                g.setColor(Theme.BRAND_MARK);
                g.fillRoundRect(12, (getHeight() - 16) / 2, 3, 16, 3, 3);
            }
            g.setFont(selected ? getFont().deriveFont(Font.BOLD) : getFont());
            g.setColor(selected ? Color.WHITE : Theme.NAV_TEXT);
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(label, 25, (getHeight() + metrics.getAscent() - metrics.getDescent()) / 2);
            g.dispose();
        }
    }

    private record BrandMark(int size) implements Icon {
        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Theme.BRAND_MARK);
            g.fillRoundRect(x, y, size, size, size / 4, size / 4);
            g.setColor(Theme.BRAND_INK);
            g.setFont(Theme.label().deriveFont(size * 0.47f));
            FontMetrics metrics = g.getFontMetrics();
            g.drawString("E", x + (size - metrics.stringWidth("E")) / 2,
                    y + (size + metrics.getAscent() - metrics.getDescent()) / 2);
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }
    }

    private record Avatar(String initials) implements Icon {
        private static final int SIZE = 34;

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Theme.NAV_SELECTED);
            g.fillOval(x, y, SIZE, SIZE);
            g.setColor(Theme.NAV_BORDER);
            g.drawOval(x, y, SIZE - 1, SIZE - 1);
            g.setColor(Color.WHITE);
            g.setFont(Theme.label());
            FontMetrics metrics = g.getFontMetrics();
            g.drawString(initials, x + (SIZE - metrics.stringWidth(initials)) / 2,
                    y + (SIZE + metrics.getAscent() - metrics.getDescent()) / 2);
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return SIZE;
        }

        @Override
        public int getIconHeight() {
            return SIZE;
        }
    }
}
