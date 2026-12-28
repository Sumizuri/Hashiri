package java.util;

public class GregorianCalendar extends Calendar {
    public GregorianCalendar() {
        super(TimeZone.getDefault());
    }

    public GregorianCalendar(TimeZone zone) {
        super(zone);
    }

    public GregorianCalendar(int year, int month, int day) {
        this(year, month, day, 0, 0, 0);
    }

    public GregorianCalendar(int year, int month, int day, int hour, int minute, int second) {
        super(TimeZone.getDefault());
        clear();
        set(year, month, day, hour, minute, second);
    }
}
