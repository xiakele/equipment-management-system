package equipmentdesk.domain;

public abstract class Item {
    private final String assetId;
    private final EquipmentModel model;
    private ItemStatus status = ItemStatus.AVAILABLE;

    protected Item(String assetId, EquipmentModel model) {
        this.assetId = assetId;
        this.model = model;
    }

    public String getAssetId() {
        return assetId;
    }

    public EquipmentModel getModel() {
        return model;
    }

    public ItemStatus getStatus() {
        return status;
    }

    public void setStatus(ItemStatus status) {
        this.status = status;
    }
}
