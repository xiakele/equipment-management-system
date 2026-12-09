package equipmentdesk.controller;

import equipmentdesk.domain.Accessory;
import equipmentdesk.domain.CatalogEntry;
import equipmentdesk.domain.Device;
import equipmentdesk.domain.EquipmentModel;
import equipmentdesk.domain.Item;
import equipmentdesk.domain.ItemStatus;
import equipmentdesk.domain.ItemType;
import equipmentdesk.storage.AppData;
import equipmentdesk.storage.DataStore;

import java.util.List;
import java.util.Set;

public class ItemController {
    private final AppData appData;
    private final DataStore dataStore;

    public ItemController(AppData appData, DataStore dataStore) {
        this.appData = appData;
        this.dataStore = dataStore;
    }

    public List<CatalogEntry> searchEquipment(String keyword) {
        // TODO
        return List.of();
    }

    public CatalogEntry getAvailability(EquipmentModel model) {
        // TODO
        return null;
    }

    public List<Item> getInventory() {
        // TODO
        return List.of();
    }

    public boolean addEquipmentModel(ItemType type, String name, String category) {
        // TODO
        return false;
    }

    public boolean registerUnit(EquipmentModel model, String assetId) {
        // TODO
        return false;
    }

    public boolean setDeviceAccessories(Device device, Set<Accessory> accessories) {
        // TODO
        return false;
    }

    public boolean updateStatus(Item item, ItemStatus status) {
        // TODO
        return false;
    }
}
