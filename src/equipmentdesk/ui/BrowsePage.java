package equipmentdesk.ui;

import equipmentdesk.domain.CatalogEntry;

import javax.swing.*;
import java.awt.*;
import java.util.List;

final class BrowsePage extends PageLayout {
    private final BorrowerWindow window;
    private final JTextField searchField = Theme.searchField("Search equipment by name");
    private final JToggleButton availableFilter = Theme.filterButton("Available");
    private final RecordTable<CatalogEntry> catalog = new RecordTable<>("Equipment catalog", "model", "models");
    private final DetailCard detail = new DetailCard();
    private List<CatalogEntry> entries = List.of();

    BrowsePage(BorrowerWindow window) {
        super("Browse equipment");
        this.window = window;

        JToggleButton allFilter = Theme.filterButton("All equipment");
        ButtonGroup filters = new ButtonGroup();
        filters.add(allFilter);
        filters.add(availableFilter);
        allFilter.setSelected(true);
        allFilter.addActionListener(event -> applyFilter());
        availableFilter.addActionListener(event -> applyFilter());
        Theme.onTextChange(searchField, this::refresh);

        JPanel filterButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filterButtons.setOpaque(false);
        filterButtons.add(allFilter);
        filterButtons.add(availableFilter);
        JPanel toolbar = new JPanel(new BorderLayout(10, 0));
        toolbar.setOpaque(false);
        toolbar.add(searchField, BorderLayout.CENTER);
        toolbar.add(filterButtons, BorderLayout.EAST);

        catalog.addTitleColumn("Equipment model", entry -> entry.model().getName(), entry -> entry.model().getCategory());
        catalog.addTextColumn("Type", entry -> Labels.itemType(entry.model().getType()));
        catalog.addTextColumn("In stock", entry -> String.valueOf(entry.availableCount()));
        catalog.addBadgeColumn("Availability", entry -> Labels.availability(entry.availableCount()));
        catalog.setEmptyText("No equipment matches this search.");
        catalog.onSelect(entry -> {
            if (entry == null) {
                detail.showEmpty("Select equipment to see its availability.");
            } else {
                window.selectEquipment(entry.model());
            }
        });

        setToolbar(toolbar);
        setList(catalog);
        setDetail(detail);
    }

    void refresh() {
        window.search(searchField.getText().trim());
    }

    void showCatalog(List<CatalogEntry> rows) {
        entries = rows;
        applyFilter();
    }

    void showDetail(CatalogEntry entry) {
        if (entry == null) {
            detail.showEmpty("Availability for this model can't be loaded right now.");
            return;
        }
        int available = entry.availableCount();
        detail.reset();
        detail.header(Labels.itemType(entry.model().getType()).toUpperCase(), entry.model().getName(),
                Labels.availability(available));
        detail.field("Available units", String.valueOf(available));
        if (available == 0) {
            detail.note("Out of stock. Check back after units are returned.", Badge.Tone.MUTED);
        }
        JButton request = Theme.primaryButton("Request checkout");
        request.setEnabled(available > 0);
        request.addActionListener(event -> window.requestCheckout(entry.model()));
        detail.actions(request);
        detail.done();
    }

    private void applyFilter() {
        catalog.setRows(availableFilter.isSelected()
                ? entries.stream().filter(entry -> entry.availableCount() > 0).toList()
                : entries);
    }
}
