package java.text;

import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public abstract class DateFormat extends Format {
    public static final int FULL = 0;
    public static final int LONG = 1;
    public static final int MEDIUM = 2;
    public static final int SHORT = 3;
    public static final int DEFAULT = 2;
    private static final String[] DAYS = {"EEEE, MMMM d, yyyy", "MMMM d, yyyy", "MMM d, yyyy", "M/d/yy"};
    private static final String[] TIMES = {"h:mm:ss a z", "h:mm:ss a z", "h:mm:ss a", "h:mm a"};
    TimeZone zone = TimeZone.getDefault();
    boolean lenient = true;

    public abstract String format(Date at);

    public abstract Date parse(String text, ParsePosition position);

    public Date parse(String text) throws ParseException {
        ParsePosition position = new ParsePosition(0);
        Date at = parse(text, position);
        if (at == null) throw new ParseException("Unparseable date: \"" + text + "\"", position.getErrorIndex());
        return at;
    }

    public void setTimeZone(TimeZone zone) {
        this.zone = zone;
    }

    public TimeZone getTimeZone() {
        return zone;
    }

    public void setLenient(boolean lenient) {
        this.lenient = lenient;
    }

    String text(Object value) {
        if (value instanceof Date) return format((Date) value);
        if (value instanceof Number) return format(new Date(((Number) value).longValue()));
        throw new IllegalArgumentException("Cannot format given Object as a Date");
    }

    public static DateFormat getDateInstance() {
        return getDateInstance(DEFAULT);
    }

    public static DateFormat getDateInstance(int style) {
        return getDateInstance(style, Locale.getDefault());
    }

    public static DateFormat getDateInstance(int style, Locale locale) {
        return new SimpleDateFormat(DAYS[style], locale);
    }

    public static DateFormat getTimeInstance(int style, Locale locale) {
        return new SimpleDateFormat(TIMES[style], locale);
    }

    public static DateFormat getDateTimeInstance() {
        return getDateTimeInstance(DEFAULT, DEFAULT);
    }

    public static DateFormat getDateTimeInstance(int day, int time) {
        return getDateTimeInstance(day, time, Locale.getDefault());
    }

    public static DateFormat getDateTimeInstance(int day, int time, Locale locale) {
        return new SimpleDateFormat(DAYS[day] + ", " + TIMES[time], locale);
    }

    public boolean isLenient() {
        return lenient;
    }

    public void setCalendar(Calendar calendar) {
        zone = calendar.getTimeZone();
    }
}
