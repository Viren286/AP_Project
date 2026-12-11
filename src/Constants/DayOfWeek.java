package Constants;

public enum DayOfWeek {
    MONDAY(1, "MON"),
    TUESDAY(2, "TUE"),
    WEDNESDAY(3, "WED"),
    THURSDAY(4, "THU"),
    FRIDAY(5, "FRI"),
    SATURDAY(6, "SAT"),
    SUNDAY(7, "SUN");

    private final int index;
    private final String shortName;

    DayOfWeek(int index, String shortName) {
        this.index = index;
        this.shortName = shortName;
    }

    public int getIndex() {
        return index;
    }

    public String getShortName() {
        return shortName;
    }

    public static DayOfWeek fromIndex(int idx) {
        for (DayOfWeek d : values()) {
            if (d.index == idx) {
                return d;
            }
        }
        throw new IllegalArgumentException("Unknown Day index: " + idx);
    }

}
