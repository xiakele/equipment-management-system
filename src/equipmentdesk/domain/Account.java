package equipmentdesk.domain;

import java.util.Locale;
import java.util.regex.Pattern;

public abstract class Account {
    private static final Pattern NET_ID = Pattern.compile("[A-Za-z0-9]+");

    private final String netId;
    private final String name;
    private boolean active = true;

    protected Account(String netId, String name) {
        this.netId = netId;
        this.name = name;
    }

    public static String normalizeNetId(String netId) {
        // Use the same account key for sign-in, provisioning, and stored credentials.
        String trimmed = netId == null ? "" : netId.strip();
        return NET_ID.matcher(trimmed).matches() ? trimmed.toLowerCase(Locale.ROOT) : null;
    }

    public String getNetId() {
        return netId;
    }

    public String getName() {
        return name;
    }

    public boolean isActive() {
        return active;
    }

    public String getEmail() {
        return netId + "@nyu.edu";
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
