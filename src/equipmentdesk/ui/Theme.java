package equipmentdesk.ui;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.icons.FlatSearchIcon;
import com.formdev.flatlaf.ui.FlatLineBorder;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.font.TextAttribute;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;

public final class Theme {
    static final Color NAV_BACKGROUND = new Color(0x182721);
    static final Color NAV_SELECTED = new Color(0x30463b);
    static final Color NAV_HOVER = new Color(0x22342b);
    static final Color NAV_BORDER = new Color(0x41554a);
    static final Color NAV_TEXT = new Color(0xc7d4cc);
    static final Color BRAND_MARK = new Color(0xcaf99d);
    static final Color BRAND_INK = new Color(0x243b28);
    static final Color WORKSPACE = new Color(0xf7f6f2);
    static final Color PANEL = Color.WHITE;
    static final Color SUBTLE_PANEL = new Color(0xf5f4f0);
    static final Color BORDER = new Color(0xe2e5de);
    static final Color TEXT_PRIMARY = new Color(0x202923);
    static final Color TEXT_SECONDARY = new Color(0x55625b);
    static final Color TEXT_MUTED = new Color(0x626d66);
    static final Color PRIMARY = new Color(0x235446);
    static final Color SELECTED_SURFACE = new Color(0xe8f2eb);

    private static final String SANS_FAMILY = "DM Sans";
    private static final String MONO_FAMILY = "IBM Plex Mono";
    private static final String BUTTON_BASE = "focusWidth:0; innerFocusWidth:0; margin:9,16,9,16;";

    private Theme() {
    }

    public static void install() {
        if (isInstalled(SANS_FAMILY)) {
            FlatLaf.setPreferredFontFamily(SANS_FAMILY);
        }
        if (isInstalled(MONO_FAMILY)) {
            FlatLaf.setPreferredMonospacedFontFamily(MONO_FAMILY);
        }
        FlatLaf.setGlobalExtraDefaults(Map.of("@accentColor", "#235446"));
        FlatLightLaf.setup();
        UIManager.put("Component.arc", 8);
        UIManager.put("Button.arc", 8);
        UIManager.put("TextComponent.arc", 8);
        UIManager.put("Component.borderColor", BORDER);
        UIManager.put("Component.focusedBorderColor", PRIMARY);
        UIManager.put("Component.focusWidth", 0);
        UIManager.put("ScrollBar.showButtons", false);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("TableHeader.height", 36);
        UIManager.put("Table.selectionBackground", SELECTED_SURFACE);
        UIManager.put("Table.selectionForeground", TEXT_PRIMARY);
        UIManager.put("Table.selectionInactiveBackground", SELECTED_SURFACE);
        UIManager.put("Table.selectionInactiveForeground", TEXT_PRIMARY);
    }

    static Font display() {
        return tracked(font(Font.BOLD, 42f), -0.035f);
    }

    static Font title() {
        return tracked(font(Font.BOLD, 28f), -0.02f);
    }

    static Font heading() {
        return font(Font.BOLD, 19f);
    }

    static Font emphasis() {
        return font(Font.BOLD, 15f);
    }

    static Font body() {
        return font(Font.PLAIN, 14f);
    }

    static Font label() {
        return font(Font.BOLD, 13f);
    }

    static Font meta() {
        return font(Font.PLAIN, 13f);
    }

    static Font small() {
        return font(Font.PLAIN, 12f);
    }

    static Font tiny() {
        return tracked(font(Font.BOLD, 11f), 0.06f);
    }

    static Font mono(float size) {
        Font monospaced = UIManager.getFont("monospaced.font");
        Font base = monospaced != null ? monospaced : new Font(Font.MONOSPACED, Font.PLAIN, 12);
        return base.deriveFont(Font.PLAIN, size);
    }

    static JLabel text(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    static JTextArea wrapped(String text, Font font, Color color, int width) {
        JTextArea area = new JTextArea();
        area.setFont(font);
        area.setForeground(color);
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setBackground(new Color(0, 0, 0, 0));
        area.setBorder(null);
        area.setHighlighter(null);
        area.setLineWrap(width > 0);
        area.setWrapStyleWord(true);
        setWrappedText(area, text, width);
        return area;
    }

    static void setWrappedText(JTextArea area, String text, int width) {
        area.setText(text);
        area.setPreferredSize(null);
        if (width > 0) {
            area.setSize(width, Short.MAX_VALUE);
            area.setPreferredSize(new Dimension(width, area.getPreferredSize().height));
        }
    }

    static JPanel recordRow(String name, String code, JComponent trailing) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        JPanel text = new JPanel(new GridLayout(2, 1, 0, 2));
        text.setOpaque(false);
        text.add(text(name, label(), TEXT_PRIMARY));
        text.add(text(code, mono(12f), TEXT_MUTED));
        row.add(text, BorderLayout.CENTER);
        if (trailing != null) {
            JPanel holder = new JPanel(new GridBagLayout());
            holder.setOpaque(false);
            holder.add(trailing);
            row.add(holder, BorderLayout.EAST);
        }
        return row;
    }

    static JButton primaryButton(String text) {
        return button(text, "background:#235446; foreground:#ffffff; focusedBackground:#235446;"
                + " hoverBackground:#1c4539; pressedBackground:#163a30; borderWidth:0;"
                + " default.background:#235446; default.foreground:#ffffff; default.focusedBackground:#235446;"
                + " default.hoverBackground:#1c4539; default.pressedBackground:#163a30; default.borderWidth:0;"
                + " disabledBackground:#e2e5de; disabledText:#8a948d;");
    }

    static JButton secondaryButton(String text) {
        return button(text, "background:#ffffff; foreground:#202923; focusedBackground:#ffffff;"
                + " borderColor:#e2e5de; focusedBorderColor:#235446; hoverBackground:#f5f4f0;"
                + " pressedBackground:#ebeae5; disabledText:#8a948d;");
    }

    static JButton destructiveButton(String text) {
        return button(text, "background:#f9e7e4; foreground:#8e3433; focusedBackground:#f9e7e4;"
                + " hoverBackground:#f4d9d5; pressedBackground:#efcdc8; borderWidth:0;"
                + " default.background:#f9e7e4; default.foreground:#8e3433; default.focusedBackground:#f9e7e4;"
                + " default.hoverBackground:#f4d9d5; default.pressedBackground:#efcdc8; default.borderWidth:0;"
                + " disabledBackground:#f1efea; disabledText:#a49a98;");
    }

    static JToggleButton filterButton(String text) {
        JToggleButton button = new JToggleButton(text);
        button.putClientProperty(FlatClientProperties.STYLE, BUTTON_BASE
                + " background:#ffffff; borderColor:#e2e5de; selectedBackground:#e8f2eb; selectedForeground:#235446;");
        button.setFont(label());
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    static JTextField textField() {
        JTextField field = new JTextField();
        styleField(field);
        return field;
    }

    static JPasswordField passwordField() {
        JPasswordField field = new JPasswordField();
        styleField(field);
        field.putClientProperty(FlatClientProperties.STYLE, "margin:9,12,9,12; showRevealButton:true;");
        return field;
    }

    static JTextField searchField(String placeholder) {
        JTextField field = textField();
        field.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        field.putClientProperty(FlatClientProperties.TEXT_FIELD_LEADING_ICON, new FlatSearchIcon());
        return field;
    }

    static void onTextChange(JTextComponent field, Runnable action) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                action.run();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                action.run();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                action.run();
            }
        });
    }

    static ListCellRenderer<Object> listRenderer(Function<Object, String> text) {
        return listRenderer(text, "");
    }

    static ListCellRenderer<Object> listRenderer(Function<Object, String> text, String placeholder) {
        return new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean selected, boolean focused) {
                super.getListCellRendererComponent(list, value, index, selected, focused);
                setText(value == null ? placeholder : text.apply(value));
                return this;
            }
        };
    }

    static void styleCard(JComponent component, Insets insets) {
        component.putClientProperty(FlatClientProperties.STYLE, "arc:12");
        component.setBackground(PANEL);
        component.setBorder(new FlatLineBorder(insets, BORDER, 1f, 12));
    }

    static <C extends JComponent> C leftAligned(C component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        return component;
    }

    static <C extends JComponent> C fullWidth(C component) {
        leftAligned(component);
        component.setMaximumSize(new Dimension(Integer.MAX_VALUE, component.getPreferredSize().height));
        return component;
    }

    static void setUpWindow(JFrame frame, JComponent content) {
        frame.setContentPane(content);
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(1120, 720));
        frame.setSize(1360, 840);
        frame.setLocationRelativeTo(null);
    }

    private static JButton button(String text, String style) {
        JButton button = new JButton(text);
        button.putClientProperty(FlatClientProperties.STYLE, BUTTON_BASE + " " + style);
        button.setFont(label());
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    private static void styleField(JTextField field) {
        field.putClientProperty(FlatClientProperties.STYLE, "margin:9,12,9,12;");
        field.setFont(body());
    }

    private static Font font(int style, float size) {
        return UIManager.getFont("defaultFont").deriveFont(style, size);
    }

    private static Font tracked(Font font, float tracking) {
        return font.deriveFont(Map.of(TextAttribute.TRACKING, tracking));
    }

    private static boolean isInstalled(String family) {
        String[] families = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        return Arrays.asList(families).contains(family);
    }
}
