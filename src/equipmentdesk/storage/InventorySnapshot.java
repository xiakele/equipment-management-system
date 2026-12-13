package equipmentdesk.storage;

import equipmentdesk.domain.Accessory;
import equipmentdesk.domain.Borrower;
import equipmentdesk.domain.CheckoutRequest;
import equipmentdesk.domain.Device;
import equipmentdesk.domain.EquipmentModel;
import equipmentdesk.domain.Item;
import equipmentdesk.domain.ItemStatus;
import equipmentdesk.domain.ItemType;
import equipmentdesk.domain.Loan;
import equipmentdesk.domain.LoanStatus;
import equipmentdesk.domain.RequestStatus;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;

// Callers hold the AppData lock through staging, atomic file replacement and the live update.
public final class InventorySnapshot {
    private final List<EquipmentModel> models;
    private final Map<Item, ItemStatus> items = new LinkedHashMap<>();
    private final Map<Device, Set<Accessory>> bundles = new HashMap<>();
    private final Map<CheckoutRequest, RequestStatus> requests = new LinkedHashMap<>();
    private final Map<Loan, LoanState> loans = new LinkedHashMap<>();

    public InventorySnapshot(AppData data) {
        models = new ArrayList<>(data.getModels());
        for (Item item : data.getItems()) {
            putItem(item, item.getStatus());
        }
        for (CheckoutRequest request : data.getRequests()) {
            putRequest(request, request.getStatus());
        }
        for (Loan loan : data.getLoans()) {
            putLoan(loan);
        }
    }

    public void addModel(EquipmentModel model) {
        models.add(model);
    }

    public void putItem(Item item, ItemStatus status) {
        items.put(item, status);
    }

    public void setAccessories(Device device, Set<Accessory> accessories) {
        bundles.put(device, new LinkedHashSet<>(accessories));
    }

    public void putRequest(CheckoutRequest request, RequestStatus status) {
        requests.put(request, status);
    }

    public void putLoan(Loan loan) {
        loans.put(loan, new LoanState(loan.getStatus(), loan.getDueDate(), loan.getExtensionCount(),
                loan.getClosedOn()));
    }

    public void putLoan(Loan loan, LoanStatus status) {
        loans.put(loan, new LoanState(status, loan.getDueDate(), loan.getExtensionCount(), null));
    }

    public void putExtendedLoan(Loan loan, int days) {
        loans.put(loan, new LoanState(LoanStatus.ACTIVE, loan.getDueDate().plusDays(days),
                loan.getExtensionCount() + 1, null));
    }

    public void putClosedLoan(Loan loan, LocalDate today) {
        loans.put(loan, new LoanState(LoanStatus.CLOSED, loan.getDueDate(), loan.getExtensionCount(), today));
    }

    Properties encode() {
        Properties p = new Properties();
        p.setProperty("version", "1");
        p.setProperty("model.count", Integer.toString(models.size()));
        for (int i = 0; i < models.size(); i++) {
            String key = "model." + i + ".";
            EquipmentModel model = models.get(i);
            p.setProperty(key + "name", model.getName());
            p.setProperty(key + "type", model.getType().name());
            p.setProperty(key + "category", model.getCategory());
        }
        p.setProperty("item.count", Integer.toString(items.size()));
        int index = 0;
        for (var entry : items.entrySet()) {
            String key = "item." + index++ + ".";
            Item item = entry.getKey();
            p.setProperty(key + "id", item.getAssetId());
            p.setProperty(key + "model", item.getModel().getName());
            p.setProperty(key + "status", entry.getValue().name());
            if (item instanceof Device device) {
                int count = 0;
                for (Accessory accessory : bundles.getOrDefault(device, device.getAccessories())) {
                    p.setProperty(key + "accessory." + count++, accessory.getAssetId());
                }
                p.setProperty(key + "accessory.count", Integer.toString(count));
            }
        }
        p.setProperty("request.count", Integer.toString(requests.size()));
        index = 0;
        for (var entry : requests.entrySet()) {
            String key = "request." + index++ + ".";
            CheckoutRequest request = entry.getKey();
            p.setProperty(key + "id", request.getRequestId());
            p.setProperty(key + "borrower", request.getBorrower().getNetId());
            p.setProperty(key + "unit", request.getAssignedUnit().getAssetId());
            p.setProperty(key + "date", request.getSubmittedOn().toString());
            p.setProperty(key + "status", entry.getValue().name());
        }
        p.setProperty("loan.count", Integer.toString(loans.size()));
        index = 0;
        for (var entry : loans.entrySet()) {
            String key = "loan." + index++ + ".";
            Loan loan = entry.getKey();
            LoanState state = entry.getValue();
            p.setProperty(key + "id", loan.getLoanId());
            p.setProperty(key + "request", loan.getRequest().getRequestId());
            p.setProperty(key + "date", loan.getCheckedOutOn().toString());
            p.setProperty(key + "due", state.dueDate().toString());
            p.setProperty(key + "status", state.status().name());
            p.setProperty(key + "extensions", Integer.toString(state.extensionCount()));
            if (state.closedOn() != null) {
                p.setProperty(key + "closed", state.closedOn().toString());
            }
            List<Item> units = loan.getItems();
            p.setProperty(key + "item.count", Integer.toString(units.size()));
            for (int i = 0; i < units.size(); i++) {
                p.setProperty(key + "item." + i, units.get(i).getAssetId());
            }
        }
        return p;
    }

    static void restore(AppData data, Properties p) {
        if (!"1".equals(p.getProperty("version"))) {
            throw new IllegalArgumentException("Unsupported inventory version");
        }
        Map<String, EquipmentModel> byName = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        int modelCount = count(p, "model.count");
        for (int i = 0; i < modelCount; i++) {
            String key = "model." + i + ".";
            EquipmentModel model = new EquipmentModel(required(p, key + "name"),
                    ItemType.valueOf(required(p, key + "type")), required(p, key + "category"));
            if (byName.put(model.getName(), model) != null) {
                throw new IllegalArgumentException("Duplicate model name");
            }
            data.addEquipmentModel(model);
        }

        int itemCount = count(p, "item.count");
        Map<String, Item> byId = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (int i = 0; i < itemCount; i++) {
            String key = "item." + i + ".";
            String id = required(p, key + "id");
            EquipmentModel model = byName.get(required(p, key + "model"));
            if (model == null || byId.containsKey(id)) {
                throw new IllegalArgumentException("Unknown model or duplicate asset ID");
            }
            Item item = model.getType() == ItemType.DEVICE ? new Device(id, model) : new Accessory(id, model);
            byId.put(id, item);
            data.addItem(item);
        }

        // Rebuild links before restoring reservations, which prevent bundle edits.
        List<Item> units = data.getItems();
        Set<Accessory> assigned = new HashSet<>();
        for (int i = 0; i < units.size(); i++) {
            if (units.get(i) instanceof Device device) {
                String key = "item." + i + ".accessory.";
                Set<Accessory> accessories = new LinkedHashSet<>();
                int size = count(p, key + "count");
                for (int j = 0; j < size; j++) {
                    Item unit = byId.get(required(p, key + j));
                    if (!(unit instanceof Accessory accessory) || !assigned.add(accessory)) {
                        throw new IllegalArgumentException("Unknown or duplicate accessory");
                    }
                    accessories.add(accessory);
                }
                device.setAccessories(accessories);
            }
        }
        for (int i = 0; i < units.size(); i++) {
            Item item = units.get(i);
            ItemStatus status = ItemStatus.valueOf(required(p, "item." + i + ".status"));
            if (status == ItemStatus.CHECKED_OUT) {
                item.setStatus(ItemStatus.RESERVED);
            }
            if (status != ItemStatus.AVAILABLE) {
                item.setStatus(status);
            }
        }
        // Earlier formats had no request or loan section.
        p.putIfAbsent("request.count", "0");
        p.putIfAbsent("loan.count", "0");
        restoreRequests(data, p, byId, assigned);
        restoreLoans(data, p, byId);
        if (!new InventorySnapshot(data).encode().equals(p)) {
            throw new IllegalArgumentException("Inconsistent inventory fields");
        }
    }

    private static void restoreRequests(AppData data, Properties p, Map<String, Item> byId, Set<Accessory> bundled) {
        Set<String> ids = new HashSet<>();
        Set<Item> reserved = new HashSet<>();
        int requestCount = count(p, "request.count");
        for (int i = 0; i < requestCount; i++) {
            String key = "request." + i + ".";
            String id = required(p, key + "id");
            Item unit = byId.get(required(p, key + "unit"));
            if (!ids.add(id) || unit == null
                    || !(data.findAccount(required(p, key + "borrower")) instanceof Borrower borrower)) {
                throw new IllegalArgumentException("Invalid request ID, borrower or assigned unit");
            }
            CheckoutRequest request = new CheckoutRequest(id, borrower, unit.getModel(), unit, date(p, key + "date"));
            RequestStatus status = RequestStatus.valueOf(required(p, key + "status"));
            switch (status) {
                case PENDING -> { }
                case APPROVED -> request.approve();
                case REJECTED -> request.reject();
                case FULFILLED -> {
                    request.approve();
                    request.markFulfilled();
                }
            }
            if (request.isOpen() && (unit.getStatus() != ItemStatus.RESERVED || bundled.contains(unit)
                    || !reserved.add(unit))) {
                throw new IllegalArgumentException("Invalid or duplicate reservation");
            }
            data.addRequest(request);
        }
        if (byId.values().stream().anyMatch(item -> item.getStatus() == ItemStatus.RESERVED && !reserved.contains(item))) {
            throw new IllegalArgumentException("Reservation has no open request");
        }
    }

    private static void restoreLoans(AppData data, Properties p, Map<String, Item> byId) {
        Map<String, CheckoutRequest> requests = new HashMap<>();
        for (CheckoutRequest request : data.getRequests()) {
            requests.put(request.getRequestId(), request);
        }
        Set<String> ids = new HashSet<>();
        Set<CheckoutRequest> fulfilled = new HashSet<>();
        Set<Item> lent = new HashSet<>();
        int loanCount = count(p, "loan.count");
        for (int i = 0; i < loanCount; i++) {
            String key = "loan." + i + ".";
            String id = required(p, key + "id");
            CheckoutRequest request = requests.get(required(p, key + "request"));
            if (!ids.add(id) || request == null || request.getStatus() != RequestStatus.FULFILLED
                    || !fulfilled.add(request)) {
                throw new IllegalArgumentException("Invalid loan ID or request");
            }
            Loan loan = new Loan(id, request, date(p, key + "date"), date(p, key + "due"),
                    count(p, key + "extensions"));
            int itemCount = count(p, key + "item.count");
            for (int j = 0; j < itemCount; j++) {
                Item item = byId.get(required(p, key + "item." + j));
                if (item == null) {
                    throw new IllegalArgumentException("Unknown loan item");
                }
                loan.addItem(item);
            }
            switch (LoanStatus.valueOf(required(p, key + "status"))) {
                case ACTIVE -> { }
                case EXTENSION_PENDING -> loan.markExtensionPending();
                case RETURN_PENDING -> loan.markReturnPending();
                case CLOSED -> {
                    loan.markReturnPending();
                    loan.close(date(p, key + "closed"));
                }
            }
            Item unit = request.getAssignedUnit();
            Set<Accessory> bundle = unit instanceof Device device ? device.getAccessories() : Collections.emptySet();
            if (loan.getItems().isEmpty() || (loan.getStatus() != LoanStatus.CLOSED && !loan.getItems().stream()
                    .allMatch(item -> item.getStatus() == ItemStatus.CHECKED_OUT && lent.add(item)
                            && (item == unit || bundle.contains(item))))) {
                throw new IllegalArgumentException("Invalid items on loan " + id);
            }
            data.addLoan(loan);
        }
        if (byId.values().stream().anyMatch(item -> item.getStatus() == ItemStatus.CHECKED_OUT && !lent.contains(item))
                || data.getRequests().stream().anyMatch(request -> request.getStatus() == RequestStatus.FULFILLED
                && !fulfilled.contains(request))) {
            throw new IllegalArgumentException("Checked-out item or fulfilled request has no open loan");
        }
    }

    private static LocalDate date(Properties p, String key) {
        try {
            return LocalDate.parse(required(p, key));
        } catch (DateTimeParseException invalid) {
            throw new IllegalArgumentException("Invalid date for " + key, invalid);
        }
    }

    private static int count(Properties p, String key) {
        int count = Integer.parseInt(required(p, key));
        if (count < 0 || count > p.size()) {
            throw new IllegalArgumentException("Invalid count for " + key);
        }
        return count;
    }

    private static String required(Properties p, String key) {
        String value = p.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing inventory property " + key);
        }
        return value;
    }

    private record LoanState(LoanStatus status, LocalDate dueDate, int extensionCount, LocalDate closedOn) {
    }
}
