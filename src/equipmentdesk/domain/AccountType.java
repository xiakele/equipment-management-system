package equipmentdesk.domain;

public enum AccountType {
    STUDENT,
    TA,
    PROFESSOR,
    STUDENT_WORKER,
    STAFF;

    public Account createAccount(String netId, String name) {
        return switch (this) {
            case STUDENT -> new Student(netId, name);
            case TA -> new TA(netId, name);
            case PROFESSOR -> new Professor(netId, name);
            case STUDENT_WORKER -> new StudentWorker(netId, name);
            case STAFF -> new Staff(netId, name);
        };
    }

    public static AccountType of(Account account) {
        // Persist the stable role name so the same subtype can be restored on launch.
        if (account instanceof Student) {
            return STUDENT;
        }
        if (account instanceof TA) {
            return TA;
        }
        if (account instanceof Professor) {
            return PROFESSOR;
        }
        if (account instanceof StudentWorker) {
            return STUDENT_WORKER;
        }
        if (account instanceof Staff) {
            return STAFF;
        }
        throw new IllegalArgumentException("Unknown account subtype");
    }
}
