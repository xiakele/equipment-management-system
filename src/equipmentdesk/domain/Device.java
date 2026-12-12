package equipmentdesk.domain;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

public class Device extends Item {
    private Set<Accessory> accessories = new LinkedHashSet<>();

    public Device(String assetId, EquipmentModel model) {
        super(assetId, model);
        if (model.getType() != ItemType.DEVICE) {
            throw new IllegalArgumentException("A device requires a device model.");
        }
    }

    public Set<Accessory> getAccessories() {
        return Collections.unmodifiableSet(accessories);
    }

    public void setAccessories(Set<Accessory> accessories) {
        Set<Accessory> replacement = new LinkedHashSet<>(Objects.requireNonNull(accessories, "accessories"));
        if (replacement.contains(null)) {
            throw new IllegalArgumentException("A bundle cannot contain a null accessory.");
        }
        if (isReservedOrCheckedOut() || this.accessories.stream().anyMatch(Item::isReservedOrCheckedOut)
                || replacement.stream().anyMatch(Item::isReservedOrCheckedOut)) {
            throw new IllegalStateException("Cannot change a bundle while an item is reserved or checked out.");
        }
        this.accessories = replacement;
    }
}
