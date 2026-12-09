package equipmentdesk.domain;

public class EquipmentModel {
    private final String name;
    private final ItemType type;
    private final String category;

    public EquipmentModel(String name, ItemType type, String category) {
        this.name = name;
        this.type = type;
        this.category = category;
    }

    public String getName() {
        return name;
    }

    public ItemType getType() {
        return type;
    }

    public String getCategory() {
        return category;
    }
}
