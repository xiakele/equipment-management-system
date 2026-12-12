package equipmentdesk.storage;

public record AccountCreationResult(Status status, String setupCode) {
    public enum Status {
        CREATED, INVALID_DETAILS, DUPLICATE_NET_ID, FORBIDDEN, SAVE_FAILED
    }

    @Override
    public String toString() {
        // Keep the handoff code out of diagnostic output.
        return "AccountCreationResult[status=" + status + "]";
    }
}
