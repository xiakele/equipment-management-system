package equipmentdesk.domain;

public class Accessory extends Item {
    public Accessory(String assetId, EquipmentModel model) {
        super(assetId, model);
        if (model.getType() != ItemType.ACCESSORY) {
            throw new IllegalArgumentException("An accessory requires an accessory model.");
        }
    }

    @Override
    protected boolean canTransitionTo(ItemStatus next) {
        // Bundled accessories are selected at checkout without a separate reservation.
        return (getStatus() == ItemStatus.AVAILABLE && next == ItemStatus.CHECKED_OUT)
                || super.canTransitionTo(next);
    }
}
