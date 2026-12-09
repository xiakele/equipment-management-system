package equipmentdesk.ui;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

final class RecordTable<T> extends JPanel {
    private static final int ROW_HEIGHT = 62;

    private final List<Column<T>> columns = new ArrayList<>();
    private final RowModel model = new RowModel();
    private final JTable table = new JTable(model);
    private final JLabel countLabel = Theme.text("", Theme.small(), Theme.TEXT_MUTED);
    private final CardLayout bodyCards = new CardLayout();
    private final JPanel body = new JPanel(bodyCards);
    private final JLabel emptyLabel = Theme.text("Nothing to show yet.", Theme.meta(), Theme.TEXT_MUTED);
    private final String singular;
    private final String plural;
    private List<T> rows = List.of();
    private Consumer<T> selectionHandler = row -> { };
    private boolean updating;

    RecordTable(String title, String singular, String plural) {
        super(new BorderLayout());
        this.singular = singular;
        this.plural = plural;
        Theme.styleCard(this, new Insets(1, 1, 1, 1));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(14, 16, 14, 16));
        header.add(Theme.text(title, Theme.heading(), Theme.TEXT_PRIMARY), BorderLayout.WEST);
        header.add(countLabel, BorderLayout.EAST);

        table.setRowHeight(ROW_HEIGHT);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(Theme.BORDER);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setResizingAllowed(false);
        table.getTableHeader().setDefaultRenderer(new HeaderRenderer());
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && !updating) {
                selectionHandler.accept(getSelected());
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(Theme.PANEL);
        JPanel empty = new JPanel(new BorderLayout());
        empty.setOpaque(false);
        empty.setBorder(new CompoundBorder(new MatteBorder(1, 0, 0, 0, Theme.BORDER), new EmptyBorder(24, 16, 24, 16)));
        empty.add(emptyLabel);
        body.setOpaque(false);
        body.add(scroll, "table");
        body.add(empty, "empty");

        add(header, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    void addTitleColumn(String header, Function<T, String> title, Function<T, String> code) {
        addColumn(new Column<>(header, 260, new TitleRenderer(title, code)));
    }

    void addTextColumn(String header, Function<T, String> text) {
        addColumn(new Column<>(header, 150, new TextRenderer(text)));
    }

    void addBadgeColumn(String header, Function<T, Badge.Status> status) {
        addColumn(new Column<>(header, 170, new BadgeRenderer(status)));
    }

    void setEmptyText(String text) {
        emptyLabel.setText(text);
    }

    void onSelect(Consumer<T> handler) {
        selectionHandler = handler;
    }

    void setRows(List<T> newRows) {
        T previous = getSelected();
        updating = true;
        rows = List.copyOf(newRows);
        model.fireTableDataChanged();
        int index = previous == null ? 0 : Math.max(rows.indexOf(previous), 0);
        if (!rows.isEmpty()) {
            table.setRowSelectionInterval(index, index);
        }
        updating = false;

        countLabel.setText(rows.size() + " " + (rows.size() == 1 ? singular : plural));
        bodyCards.show(body, rows.isEmpty() ? "empty" : "table");
        table.setPreferredScrollableViewportSize(new Dimension(1, rows.size() * ROW_HEIGHT));
        revalidate();
        repaint();
        selectionHandler.accept(getSelected());
    }

    T getSelected() {
        int row = table.getSelectedRow();
        return row < 0 || row >= rows.size() ? null : rows.get(row);
    }

    private void addColumn(Column<T> column) {
        columns.add(column);
        model.fireTableStructureChanged();
        for (int index = 0; index < columns.size(); index++) {
            TableColumn tableColumn = table.getColumnModel().getColumn(index);
            tableColumn.setPreferredWidth(columns.get(index).width());
            tableColumn.setCellRenderer(columns.get(index).renderer());
        }
        TableColumn chevron = table.getColumnModel().getColumn(columns.size());
        chevron.setMinWidth(44);
        chevron.setMaxWidth(44);
        chevron.setCellRenderer(new ChevronRenderer());
    }

    private Color background(boolean selected) {
        return selected ? Theme.SELECTED_SURFACE : Theme.PANEL;
    }

    @SuppressWarnings("unchecked")
    private T row(Object value) {
        return (T) value;
    }

    private record Column<T>(String header, int width, TableCellRenderer renderer) {
    }

    private final class RowModel extends AbstractTableModel {
        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return columns.size() + 1;
        }

        @Override
        public String getColumnName(int column) {
            return column < columns.size() ? columns.get(column).header() : "";
        }

        @Override
        public Object getValueAt(int row, int column) {
            return rows.get(row);
        }
    }

    private static final class HeaderRenderer extends JLabel implements TableCellRenderer {
        HeaderRenderer() {
            setOpaque(true);
            setBackground(Theme.SUBTLE_PANEL);
            setForeground(Theme.TEXT_SECONDARY);
            setFont(Theme.tiny());
            setBorder(new CompoundBorder(new MatteBorder(1, 0, 1, 0, Theme.BORDER), new EmptyBorder(0, 16, 0, 8)));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            setText(String.valueOf(value).toUpperCase());
            return this;
        }
    }

    private final class TitleRenderer extends JPanel implements TableCellRenderer {
        private final Function<T, String> title;
        private final Function<T, String> code;
        private final JLabel titleLabel = Theme.text("", Theme.emphasis(), Theme.TEXT_PRIMARY);
        private final JLabel codeLabel = Theme.text("", Theme.mono(12f), Theme.TEXT_MUTED);

        TitleRenderer(Function<T, String> title, Function<T, String> code) {
            super(new GridBagLayout());
            this.title = title;
            this.code = code;
            setBorder(new EmptyBorder(0, 16, 0, 8));
            JPanel stack = new JPanel(new GridLayout(2, 1, 0, 2));
            stack.setOpaque(false);
            stack.add(titleLabel);
            stack.add(codeLabel);
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.weightx = 1;
            constraints.anchor = GridBagConstraints.WEST;
            constraints.fill = GridBagConstraints.HORIZONTAL;
            add(stack, constraints);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            titleLabel.setText(title.apply(row(value)));
            codeLabel.setText(code.apply(row(value)));
            setBackground(background(selected));
            return this;
        }
    }

    private final class TextRenderer extends JLabel implements TableCellRenderer {
        private final Function<T, String> text;

        TextRenderer(Function<T, String> text) {
            this.text = text;
            setOpaque(true);
            setFont(Theme.body());
            setForeground(Theme.TEXT_SECONDARY);
            setBorder(new EmptyBorder(0, 16, 0, 8));
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            setText(text.apply(row(value)));
            setBackground(background(selected));
            return this;
        }
    }

    private final class BadgeRenderer extends JPanel implements TableCellRenderer {
        private final Function<T, Badge.Status> status;
        private final Badge badge = new Badge(null);

        BadgeRenderer(Function<T, Badge.Status> status) {
            super(new GridBagLayout());
            this.status = status;
            setBorder(new EmptyBorder(0, 16, 0, 8));
            GridBagConstraints constraints = new GridBagConstraints();
            constraints.weightx = 1;
            constraints.anchor = GridBagConstraints.WEST;
            add(badge, constraints);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            badge.setStatus(status.apply(row(value)));
            setBackground(background(selected));
            return this;
        }
    }

    private final class ChevronRenderer extends JLabel implements TableCellRenderer {
        ChevronRenderer() {
            super(new ChevronIcon(ChevronIcon.Direction.RIGHT, Theme.TEXT_PRIMARY));
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focused, int row, int column) {
            setBackground(background(selected));
            return this;
        }
    }
}
