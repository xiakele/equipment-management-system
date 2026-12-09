package equipmentdesk.domain;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public class Device extends Item {
    private Set<Accessory> accessories = new LinkedHashSet<>();

    public Device(String assetId, EquipmentModel model) {
        super(assetId, model);
    }

    public Set<Accessory> getAccessories() {
        return Collections.unmodifiableSet(accessories);
    }

    public void setAccessories(Set<Accessory> accessories) {
        this.accessories = new LinkedHashSet<>(accessories);
    }
}
