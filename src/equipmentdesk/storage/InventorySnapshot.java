package equipmentdesk.storage;

import equipmentdesk.domain.Accessory;
import equipmentdesk.domain.Device;
import equipmentdesk.domain.EquipmentModel;
import equipmentdesk.domain.Item;
import equipmentdesk.domain.ItemStatus;
import equipmentdesk.domain.ItemType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;

// Callers hold the AppData lock through staging, atomic file replacement and the live update.
public final class InventorySnapshot {
    private final List<EquipmentModel> models;
    private final Map<Item, ItemStatus> items = new LinkedHashMap<>();
    private final Map<Device, Set<Accessory>> bundles = new HashMap<>();

    public InventorySnapshot(AppData data) {
        models = new ArrayList<>(data.getModels());
        for (Item item : data.getItems()) {
            putItem(item, item.getStatus());
        }
    }

    public void addModel(EquipmentModel model) {
        models.add(model);
    }

    public void putItem(Item item, ItemStatus status) {
        items.put(item, status);
    }

    public void setAccessories(Device device, Set<Accessory> accessories) {
        bundles.put(device, new LinkedHashSet<>(accessories));
    }

    Properties encode() {
        Properties p = new Properties();
        p.setProperty("version", "1");
        p.setProperty("model.count", Integer.toString(models.size()));
        for (int i = 0; i < models.size(); i++) {
            String key = "model." + i + ".";
            EquipmentModel model = models.get(i);
            p.setProperty(key + "name", model.getName());
            p.setProperty(key + "type", model.getType().name());
            p.setProperty(key + "category", model.getCategory());
        }
        p.setProperty("item.count", Integer.toString(items.size()));
        int index = 0;
        for (var entry : items.entrySet()) {
            String key = "item." + index++ + ".";
            Item item = entry.getKey();
            p.setProperty(key + "id", item.getAssetId());
            p.setProperty(key + "model", item.getModel().getName());
            p.setProperty(key + "status", entry.getValue().name());
            if (item instanceof Device device) {
                int count = 0;
                for (Accessory accessory : bundles.getOrDefault(device, device.getAccessories())) {
                    p.setProperty(key + "accessory." + count++, accessory.getAssetId());
                }
                p.setProperty(key + "accessory.count", Integer.toString(count));
            }
        }
        return p;
    }

    static void restore(AppData data, Properties p) {
        if (!"1".equals(p.getProperty("version"))) {
            throw new IllegalArgumentException("Unsupported inventory version");
        }
        Map<String, EquipmentModel> byName = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        int modelCount = count(p, "model.count");
        for (int i = 0; i < modelCount; i++) {
            String key = "model." + i + ".";
            EquipmentModel model = new EquipmentModel(required(p, key + "name"),
                    ItemType.valueOf(required(p, key + "type")), required(p, key + "category"));
            if (byName.put(model.getName(), model) != null) {
                throw new IllegalArgumentException("Duplicate model name");
            }
            data.addEquipmentModel(model);
        }

        int itemCount = count(p, "item.count");
        Map<String, Item> byId = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (int i = 0; i < itemCount; i++) {
            String key = "item." + i + ".";
            String id = required(p, key + "id");
            EquipmentModel model = byName.get(required(p, key + "model"));
            if (model == null || byId.containsKey(id)) {
                throw new IllegalArgumentException("Unknown model or duplicate asset ID");
            }
            Item item = model.getType() == ItemType.DEVICE ? new Device(id, model) : new Accessory(id, model);
            byId.put(id, item);
            data.addItem(item);
        }

        // Rebuild links before restoring reservations, which prevent bundle edits.
        List<Item> units = data.getItems();
        Set<Accessory> assigned = new HashSet<>();
        for (int i = 0; i < units.size(); i++) {
            if (units.get(i) instanceof Device device) {
                String key = "item." + i + ".accessory.";
                Set<Accessory> accessories = new LinkedHashSet<>();
                int size = count(p, key + "count");
                for (int j = 0; j < size; j++) {
                    Item unit = byId.get(required(p, key + j));
                    if (!(unit instanceof Accessory accessory) || !assigned.add(accessory)) {
                        throw new IllegalArgumentException("Unknown or duplicate accessory");
                    }
                    accessories.add(accessory);
                }
                device.setAccessories(accessories);
            }
        }
        for (int i = 0; i < units.size(); i++) {
            Item item = units.get(i);
            ItemStatus status = ItemStatus.valueOf(required(p, "item." + i + ".status"));
            if (status == ItemStatus.CHECKED_OUT) {
                item.setStatus(ItemStatus.RESERVED);
            }
            if (status != ItemStatus.AVAILABLE) {
                item.setStatus(status);
            }
        }
        if (!new InventorySnapshot(data).encode().equals(p)) {
            throw new IllegalArgumentException("Inconsistent inventory fields");
        }
    }

    private static int count(Properties p, String key) {
        int count = Integer.parseInt(required(p, key));
        if (count < 0 || count > p.size()) {
            throw new IllegalArgumentException("Invalid count for " + key);
        }
        return count;
    }

    private static String required(Properties p, String key) {
        String value = p.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing inventory property " + key);
        }
        return value;
    }
}
