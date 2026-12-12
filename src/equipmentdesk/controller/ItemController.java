package equipmentdesk.controller;

import equipmentdesk.domain.Accessory;
import equipmentdesk.domain.Admin;
import equipmentdesk.domain.Borrower;
import equipmentdesk.domain.CatalogEntry;
import equipmentdesk.domain.Device;
import equipmentdesk.domain.EquipmentModel;
import equipmentdesk.domain.Item;
import equipmentdesk.domain.ItemStatus;
import equipmentdesk.domain.ItemType;
import equipmentdesk.domain.Permission;
import equipmentdesk.domain.Session;
import equipmentdesk.storage.AppData;
import equipmentdesk.storage.DataStore;
import equipmentdesk.storage.InventorySnapshot;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class ItemController {
    private final AppData appData;
    private final DataStore dataStore;
    private final AuthenticationController auth;

    public ItemController(AppData appData, DataStore dataStore, AuthenticationController auth) {
        this.appData = appData;
        this.dataStore = dataStore;
        this.auth = auth;
    }

    public List<CatalogEntry> searchEquipment(Session session, String keyword) {
        synchronized (appData) {
            if (!canBrowse(session) || keyword == null) {
                return List.of();
            }
            return appData.findEquipmentByName(keyword).stream()
                    .map(model -> new CatalogEntry(model, appData.countAvailableUnits(model))).toList();
        }
    }

    public CatalogEntry getAvailability(Session session, EquipmentModel model) {
        synchronized (appData) {
            if (!canBrowse(session) || model == null || !appData.getModels().contains(model)) {
                return null;
            }
            return new CatalogEntry(model, appData.countAvailableUnits(model));
        }
    }

    public List<Item> getInventory(Session session) {
        synchronized (appData) {
            return canManageInventory(session) ? appData.getItems() : List.of();
        }
    }

    public boolean addEquipmentModel(Session session, ItemType type, String name, String category) {
        synchronized (appData) {
            if (!canManageInventory(session) || type == null || name == null || name.isBlank()
                    || category == null || category.isBlank()
                    || appData.getModels().stream().anyMatch(model -> model.getName().equalsIgnoreCase(name.strip()))) {
                return false;
            }
            EquipmentModel model = new EquipmentModel(name.strip(), type, category.strip());
            InventorySnapshot staged = new InventorySnapshot(appData);
            staged.addModel(model);
            if (!dataStore.saveInventory(staged)) {
                return false;
            }
            appData.addEquipmentModel(model);
            return true;
        }
    }

    public boolean registerUnit(Session session, EquipmentModel model, String assetId) {
        synchronized (appData) {
            if (!canManageInventory(session) || model == null || !appData.getModels().contains(model)
                    || assetId == null || assetId.isBlank() || appData.findItemByAssetId(assetId.strip()) != null) {
                return false;
            }
            Item unit = switch (model.getType()) {
                case DEVICE -> new Device(assetId.strip(), model);
                case ACCESSORY -> new Accessory(assetId.strip(), model);
            };
            InventorySnapshot staged = new InventorySnapshot(appData);
            staged.putItem(unit, unit.getStatus());
            if (!dataStore.saveInventory(staged)) {
                return false;
            }
            appData.addItem(unit);
            return true;
        }
    }

    public boolean setDeviceAccessories(Session session, Device device, Set<Accessory> accessories) {
        synchronized (appData) {
            if (!canManageInventory(session) || !canEdit(device) || accessories == null
                    || device.getAccessories().stream().anyMatch(appData::isInUse)) {
                return false;
            }
            Set<Accessory> selection = new LinkedHashSet<>(accessories);
            if (!selection.stream().allMatch(this::canEdit)
                    || !Collections.disjoint(selection, appData.bundledAccessoriesExcept(device))) {
                return false;
            }
            InventorySnapshot staged = new InventorySnapshot(appData);
            staged.setAccessories(device, selection);
            if (!dataStore.saveInventory(staged)) {
                return false;
            }
            device.setAccessories(selection);
            return true;
        }
    }

    public boolean updateStatus(Session session, Item item, ItemStatus status) {
        synchronized (appData) {
            if (!canManageInventory(session) || !canEdit(item) || status == null || status == item.getStatus()
                    || status == ItemStatus.RESERVED || status == ItemStatus.CHECKED_OUT) {
                return false;
            }
            InventorySnapshot staged = new InventorySnapshot(appData);
            staged.putItem(item, status);
            if (!dataStore.saveInventory(staged)) {
                return false;
            }
            item.setStatus(status);
            return true;
        }
    }

    private boolean canEdit(Item item) {
        return item != null && appData.findItemByAssetId(item.getAssetId()) == item && !appData.isInUse(item);
    }

    private boolean canBrowse(Session session) {
        return auth.isCurrentSession(session) && (session.getAccount() instanceof Borrower || canManageInventory(session));
    }

    private boolean canManageInventory(Session session) {
        return auth.isCurrentSession(session) && session.getAccount() instanceof Admin admin
                && admin.hasPermission(Permission.MANAGE_INVENTORY);
    }
}
