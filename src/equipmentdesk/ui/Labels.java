package equipmentdesk.ui;

import equipmentdesk.domain.Account;
import equipmentdesk.domain.AccountType;
import equipmentdesk.domain.Admin;
import equipmentdesk.domain.Borrower;
import equipmentdesk.domain.InspectionDisposition;
import equipmentdesk.domain.Item;
import equipmentdesk.domain.ItemStatus;
import equipmentdesk.domain.ItemType;
import equipmentdesk.domain.Loan;
import equipmentdesk.domain.Permission;
import equipmentdesk.domain.Professor;
import equipmentdesk.domain.RequestStatus;
import equipmentdesk.domain.Staff;
import equipmentdesk.domain.Student;
import equipmentdesk.domain.StudentWorker;
import equipmentdesk.domain.TA;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

final class Labels {
    private static final DateTimeFormatter FULL_DATE = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US);
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("MMM d", Locale.US);

    private Labels() {
    }

    static String date(LocalDate date) {
        return date == null ? "—" : FULL_DATE.format(date);
    }

    static String shortDate(LocalDate date) {
        return date == null ? "—" : SHORT_DATE.format(date);
    }

    static String initials(String name) {
        return Arrays.stream(name.trim().split("\\s+"))
                .filter(part -> !part.isEmpty())
                .limit(2)
                .map(part -> part.substring(0, 1).toUpperCase())
                .collect(Collectors.joining());
    }

    static String role(Account account) {
        if (account instanceof Student) {
            return "Student";
        }
        if (account instanceof TA) {
            return "TA";
        }
        if (account instanceof Professor) {
            return "Professor";
        }
        if (account instanceof StudentWorker) {
            return "Student worker";
        }
        if (account instanceof Staff) {
            return "Staff";
        }
        return "Account";
    }

    static String accountType(AccountType type) {
        return switch (type) {
            case STUDENT -> "Student";
            case TA -> "TA";
            case PROFESSOR -> "Professor";
            case STUDENT_WORKER -> "Student worker";
            case STAFF -> "Staff";
        };
    }

    static String access(Account account) {
        if (account instanceof Borrower) {
            return "Borrower";
        }
        return isFullAdmin(account) ? "Full admin" : "Lending";
    }

    static String workspace(Account account) {
        if (account instanceof Borrower) {
            return "Borrower";
        }
        return isFullAdmin(account) ? "Staff workspace" : "Lending counter";
    }

    static Badge.Status accountStatus(Account account) {
        return account.isActive()
                ? new Badge.Status("Active", Badge.Tone.POSITIVE)
                : new Badge.Status("Inactive", Badge.Tone.MUTED);
    }

    static String itemType(ItemType type) {
        return type == ItemType.DEVICE ? "Device" : "Accessory";
    }

    static Badge.Status availability(int availableCount) {
        return availableCount > 0
                ? new Badge.Status("In stock", Badge.Tone.POSITIVE)
                : new Badge.Status("Out of stock", Badge.Tone.MUTED);
    }

    static Badge.Status itemStatus(ItemStatus status) {
        return switch (status) {
            case AVAILABLE -> new Badge.Status("Available", Badge.Tone.POSITIVE);
            case RESERVED -> new Badge.Status("Reserved", Badge.Tone.PENDING);
            case CHECKED_OUT -> new Badge.Status("Checked out", Badge.Tone.INFO);
            case DAMAGED -> new Badge.Status("Damaged", Badge.Tone.NEGATIVE);
            case MISSING -> new Badge.Status("Missing", Badge.Tone.NEGATIVE);
            case RETIRED -> new Badge.Status("Retired", Badge.Tone.MUTED);
        };
    }

    static String disposition(InspectionDisposition disposition) {
        return switch (disposition) {
            case AVAILABLE -> "Available";
            case DAMAGED -> "Damaged";
            case MISSING -> "Missing";
        };
    }

    static Badge.Status requestStatus(RequestStatus status) {
        return switch (status) {
            case PENDING -> new Badge.Status("Pending", Badge.Tone.PENDING);
            case APPROVED -> new Badge.Status("Approved", Badge.Tone.POSITIVE);
            case REJECTED -> new Badge.Status("Rejected", Badge.Tone.NEGATIVE);
            case FULFILLED -> new Badge.Status("Checked out", Badge.Tone.MUTED);
        };
    }

    static Badge.Status loanStatus(Loan loan, LocalDate today) {
        return switch (loan.getStatus()) {
            case ACTIVE -> loan.isOverdue(today)
                    ? new Badge.Status("Overdue", Badge.Tone.NEGATIVE)
                    : new Badge.Status("Active", Badge.Tone.POSITIVE);
            case EXTENSION_PENDING -> new Badge.Status("Extension pending", Badge.Tone.PENDING);
            case RETURN_PENDING -> new Badge.Status("Return pending", Badge.Tone.PENDING);
            case CLOSED -> new Badge.Status("Closed", Badge.Tone.MUTED);
        };
    }

    static String loanTitle(Loan loan) {
        return loan.getItems().isEmpty() ? loan.getLoanId() : loan.getItems().get(0).getModel().getName();
    }

    static String assetId(Item item) {
        return item == null ? "—" : item.getAssetId();
    }

    static String eyebrow(String first, String second) {
        return first + "  /  " + second.toUpperCase();
    }

    private static boolean isFullAdmin(Account account) {
        return account instanceof Admin admin && admin.hasPermission(Permission.MANAGE_ACCOUNTS);
    }
}
