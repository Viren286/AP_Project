package Constants;

public enum UserRole {
    ADMIN(0),
    INSTRUCTOR(1),
    STUDENT(2);

    private final int index;

    UserRole(int index) {
        this.index = index;
    }

    public int getIndex() {
        return index;
    }

    public static UserRole fromIndex(int idx) {
        for (UserRole r : values()) {
            if (r.index == idx) {
                return r;
            }
        }
        throw new IllegalArgumentException("Unknown Role index: " + idx);
    }
}
