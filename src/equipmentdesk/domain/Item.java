package equipmentdesk.domain;

import java.util.Objects;

public abstract class Item {
    private final String assetId;
    private final EquipmentModel model;
    private ItemStatus status = ItemStatus.AVAILABLE;

    protected Item(String assetId, EquipmentModel model) {
        if (assetId == null || assetId.isBlank()) {
            throw new IllegalArgumentException("Asset ID is required.");
        }
        this.assetId = assetId;
        this.model = Objects.requireNonNull(model, "model");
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

    public final void setStatus(ItemStatus next) {
        Objects.requireNonNull(next, "status");
        if (next == status || !canTransitionTo(next)) {
            throw new IllegalStateException("Cannot change item " + assetId + " from " + status + " to " + next);
        }
        status = next;
    }

    protected boolean canTransitionTo(ItemStatus next) {
        return switch (status) {
            case AVAILABLE -> next != ItemStatus.CHECKED_OUT;
            case RESERVED -> next == ItemStatus.AVAILABLE || next == ItemStatus.CHECKED_OUT;
            case CHECKED_OUT -> next == ItemStatus.AVAILABLE || next == ItemStatus.DAMAGED
                    || next == ItemStatus.MISSING;
            case DAMAGED, MISSING, RETIRED -> next != ItemStatus.RESERVED && next != ItemStatus.CHECKED_OUT;
        };
    }

    final boolean isReservedOrCheckedOut() {
        return status == ItemStatus.RESERVED || status == ItemStatus.CHECKED_OUT;
    }
}
