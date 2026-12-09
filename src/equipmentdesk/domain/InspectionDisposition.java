package equipmentdesk.domain;

public enum InspectionDisposition {
    AVAILABLE,
    DAMAGED,
    MISSING;

    public ItemStatus toItemStatus() {
        return switch (this) {
            case AVAILABLE -> ItemStatus.AVAILABLE;
            case DAMAGED -> ItemStatus.DAMAGED;
            case MISSING -> ItemStatus.MISSING;
        };
    }
}
