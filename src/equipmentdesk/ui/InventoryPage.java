package equipmentdesk.ui;

import equipmentdesk.domain.Accessory;
import equipmentdesk.domain.Device;
import equipmentdesk.domain.EquipmentModel;
import equipmentdesk.domain.Item;
import equipmentdesk.domain.ItemStatus;
import equipmentdesk.domain.ItemType;

import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

final class InventoryPage extends PageLayout {
    private static final ItemStatus[] MANUAL_STATUSES = {
            ItemStatus.AVAILABLE, ItemStatus.DAMAGED, ItemStatus.MISSING, ItemStatus.RETIRED
    };

    private final AdminWindow window;
    private final JTextField searchField = Theme.searchField("Search inventory by name or asset ID");
    private final RecordTable<Item> units = new RecordTable<>("Registered units", "item", "items");
    private final DetailCard detail = new DetailCard();
    private List<Item> items = List.of();
    private List<EquipmentModel> models = List.of();

    InventoryPage(AdminWindow window) {
        super("Inventory");
        this.window = window;
        JButton addModel = Theme.secondaryButton("Add model");
        addModel.addActionListener(event -> showAddModel());
        JButton registerUnit = Theme.primaryButton("Register unit");
        registerUnit.addActionListener(event -> showRegisterUnit());
        addHeaderAction(addModel);
        addHeaderAction(registerUnit);
        Theme.onTextChange(searchField, this::applySearch);

        units.addTitleColumn("Equipment / asset", item -> item.getModel().getName(), Item::getAssetId);
        units.addTextColumn("Type", item -> Labels.itemType(item.getModel().getType()));
        units.addTextColumn("Category", item -> item.getModel().getCategory());
        units.addBadgeColumn("Status", item -> Labels.itemStatus(item.getStatus()));
        units.setEmptyText("No registered units match this search.");
        units.onSelect(this::showDetail);
        setToolbar(searchField);
        setList(units);
        setDetail(detail);
    }

    void setInventory(List<Item> items, List<EquipmentModel> models) {
        this.items = items;
        this.models = models;
        applySearch();
    }

    private void applySearch() {
        String keyword = searchField.getText().trim().toLowerCase(Locale.ROOT);
        units.setRows(items.stream()
                .filter(item -> item.getModel().getName().toLowerCase(Locale.ROOT).contains(keyword)
                        || item.getAssetId().toLowerCase(Locale.ROOT).contains(keyword))
                .toList());
    }

    private void showDetail(Item item) {
        if (item == null) {
            detail.showEmpty("Select a unit to see its status and bundle.");
            return;
        }
        boolean flowControlled = item.getStatus() == ItemStatus.RESERVED || item.getStatus() == ItemStatus.CHECKED_OUT;
        detail.reset();
        detail.header(Labels.eyebrow(item.getAssetId(), Labels.itemType(item.getModel().getType())),
                item.getModel().getName(), Labels.itemStatus(item.getStatus()));
        if (item instanceof Device device) {
            detail.subheading("Fixed accessory bundle");
            if (device.getAccessories().isEmpty()) {
                detail.text("No accessories in this bundle.");
            }
            for (Accessory accessory : device.getAccessories()) {
                detail.itemRow(accessory.getModel().getName(), accessory.getAssetId(),
                        new Badge(Labels.itemStatus(accessory.getStatus())));
            }
        }
        if (flowControlled) {
            detail.note("Checkout and examination manage this status while the item is reserved or checked out.",
                    Badge.Tone.INFO);
        }

        JButton updateStatus = Theme.secondaryButton("Update status");
        updateStatus.setEnabled(!flowControlled);
        updateStatus.addActionListener(event -> showUpdateStatus(item));
        JButton history = Theme.secondaryButton("View holder & loan history");
        history.addActionListener(event -> window.openLoanHistory(item.getAssetId()));
        if (item instanceof Device device) {
            JButton editBundle = Theme.primaryButton("Edit accessory bundle");
            editBundle.setEnabled(!flowControlled);
            editBundle.addActionListener(event -> showEditBundle(device));
            detail.actions(editBundle, updateStatus, history);
        } else {
            detail.actions(updateStatus, history);
        }
        detail.done();
    }

    private void showAddModel() {
        FormDialog dialog = new FormDialog(window, "Add equipment model", "Add model");
        JComboBox<ItemType> type = dialog.addField("Type", new JComboBox<>(ItemType.values()));
        type.setRenderer(Theme.listRenderer(value -> Labels.itemType((ItemType) value)));
        JTextField name = dialog.addField("Model name", Theme.textField());
        JTextField category = dialog.addField("Category", Theme.textField());
        dialog.addNote("New models start with no units. Register units to make them available.", Badge.Tone.INFO);
        dialog.setValidator(() -> name.getText().isBlank() || category.getText().isBlank()
                ? "Enter a model name and a category."
                : null);
        if (dialog.open()) {
            window.addEquipmentModel((ItemType) type.getSelectedItem(), name.getText().trim(),
                    category.getText().trim());
        }
    }

    private void showRegisterUnit() {
        FormDialog dialog = new FormDialog(window, "Register unit", "Register unit");
        JComboBox<EquipmentModel> model = dialog.addField("Equipment model",
                new JComboBox<>(models.toArray(new EquipmentModel[0])));
        model.setRenderer(Theme.listRenderer(value -> ((EquipmentModel) value).getName()));
        JTextField assetId = dialog.addField("Asset ID", Theme.textField());
        assetId.setFont(Theme.mono(13f));
        dialog.addReadOnly("Initial status", Labels.itemStatus(ItemStatus.AVAILABLE).text());
        if (models.isEmpty()) {
            dialog.addNote("Add an equipment model before registering units.", Badge.Tone.PENDING);
            dialog.setConfirmEnabled(false);
        }
        dialog.setValidator(() -> assetId.getText().isBlank() ? "Enter an asset ID." : null);
        if (dialog.open()) {
            window.registerUnit((EquipmentModel) model.getSelectedItem(), assetId.getText().trim());
        }
    }

    private void showEditBundle(Device device) {
        FormDialog dialog = new FormDialog(window, "Edit accessory bundle", "Save bundle");
        dialog.addReadOnly("Device", device.getModel().getName() + " · " + device.getAssetId());
        Map<JCheckBox, Accessory> choices = new LinkedHashMap<>();
        JPanel list = new JPanel(new GridLayout(0, 1, 0, 6));
        list.setOpaque(false);
        for (Item item : items) {
            if (item instanceof Accessory accessory) {
                JCheckBox box = new JCheckBox(accessory.getModel().getName() + "  ·  " + accessory.getAssetId());
                box.setFont(Theme.body());
                box.setOpaque(false);
                box.setSelected(device.getAccessories().contains(accessory));
                boolean assignedElsewhere = items.stream().anyMatch(unit -> unit instanceof Device other
                        && other != device && other.getAccessories().contains(accessory));
                if (assignedElsewhere || accessory.getStatus() == ItemStatus.RESERVED
                        || accessory.getStatus() == ItemStatus.CHECKED_OUT) {
                    box.setEnabled(false);
                    box.setText(box.getText() + (assignedElsewhere ? " (in another bundle)" : " (in use)"));
                }
                choices.put(box, accessory);
                list.add(box);
            }
        }
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setPreferredSize(new Dimension(0, Math.min(list.getPreferredSize().height + 4, 220)));
        dialog.addField("Accessories", scroll);
        dialog.addNote("Bundled accessories are lent with this device and can't be requested on their own.",
                Badge.Tone.INFO);
        if (dialog.open()) {
            Set<Accessory> selected = new LinkedHashSet<>();
            choices.forEach((box, accessory) -> {
                if (box.isSelected()) {
                    selected.add(accessory);
                }
            });
            window.setDeviceAccessories(device, selected);
        }
    }

    private void showUpdateStatus(Item item) {
        FormDialog dialog = new FormDialog(window, "Update item status", "Save status");
        dialog.addReadOnly("Item", item.getModel().getName() + " · " + item.getAssetId());
        JComboBox<ItemStatus> status = dialog.addField("Status", new JComboBox<>(MANUAL_STATUSES));
        status.setRenderer(Theme.listRenderer(value -> Labels.itemStatus((ItemStatus) value).text()));
        status.setSelectedItem(item.getStatus());
        dialog.addNote("Retiring this item blocks future checkouts. Its loan history stays on file.",
                Badge.Tone.INFO);
        if (dialog.open() && status.getSelectedItem() != item.getStatus()) {
            window.setStatus(item, (ItemStatus) status.getSelectedItem());
        }
    }
}
