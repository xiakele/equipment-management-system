package equipmentdesk.domain;

import java.util.Objects;

public class EquipmentModel {
    private final String name;
    private final ItemType type;
    private final String category;

    public EquipmentModel(String name, ItemType type, String category) {
        if (name == null || name.isBlank() || category == null || category.isBlank()) {
            throw new IllegalArgumentException("Model name and category are required.");
        }
        this.name = name;
        this.type = Objects.requireNonNull(type, "type");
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
