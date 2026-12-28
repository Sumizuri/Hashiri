package java.util;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public class Calendar implements Comparable<Calendar>, Cloneable {
    public static final int ERA = 0;
    public static final int YEAR = 1;
    public static final int MONTH = 2;
    public static final int WEEK_OF_YEAR = 3;
    public static final int WEEK_OF_MONTH = 4;
    public static final int DATE = 5;
    public static final int DAY_OF_MONTH = 5;
    public static final int DAY_OF_YEAR = 6;
    public static final int DAY_OF_WEEK = 7;
    public static final int AM_PM = 9;
    public static final int HOUR = 10;
    public static final int HOUR_OF_DAY = 11;
    public static final int MINUTE = 12;
    public static final int SECOND = 13;
    public static final int MILLISECOND = 14;
    public static final int SUNDAY = 1;
    public static final int MONDAY = 2;
    public static final int JANUARY = 0;
    public static final int DECEMBER = 11;
    public static final int AM = 0;
    public static final int PM = 1;

    private TimeZone zone;
    // The time as the clocks of the zone show it, or none while the parts below are newer.
    private long millis;
    private int[] parts;

    protected Calendar(TimeZone zone) {
        this.zone = zone;
        this.millis = System.currentTimeMillis();
    }

    public static Calendar getInstance() {
        return new GregorianCalendar();
    }

    public static Calendar getInstance(TimeZone zone) {
        return new GregorianCalendar(zone);
    }

    public static Calendar getInstance(Locale locale) {
        return new GregorianCalendar();
    }

    public static Calendar getInstance(TimeZone zone, Locale locale) {
        return new GregorianCalendar(zone);
    }

    // Year, month from zero, day, hour, minute, second and millisecond. Too large a part runs over into the next.
    private int[] parts() {
        if (parts != null) return parts;
        LocalDateTime at = LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), zone.toZoneId());
        parts = new int[] {at.getYear(), at.getMonthValue() - 1, at.getDayOfMonth(), at.getHour(), at.getMinute(), at.getSecond(), (int) Math.floorMod(millis, 1000L)};
        return parts;
    }

    private void settle() {
        int year = parts[0] + Math.floorDiv(parts[1], 12);
        LocalDateTime at = LocalDateTime.of(year, Math.floorMod(parts[1], 12) + 1, 1, 0, 0);
        at = at.plusDays(parts[2] - 1).plus(parts[3], ChronoUnit.HOURS).plus(parts[4], ChronoUnit.MINUTES).plus(parts[5], ChronoUnit.SECONDS).plus(parts[6], ChronoUnit.MILLIS);
        millis = at.atZone(zone.toZoneId()).toInstant().toEpochMilli();
        parts = null;
    }

    private static int slot(int field) {
        switch (field) {
            case YEAR: return 0;
            case MONTH: return 1;
            case DAY_OF_MONTH: return 2;
            case HOUR_OF_DAY: return 3;
            case MINUTE: return 4;
            case SECOND: return 5;
            case MILLISECOND: return 6;
            default: throw new IllegalArgumentException("Calendar field " + field);
        }
    }

    public int get(int field) {
        int[] p = parts();
        if (field == HOUR) return p[3] % 12;
        if (field == AM_PM) return p[3] / 12;
        if (field == ERA) return 1;
        long day = java.time.LocalDate.of(p[0], p[1] + 1, p[2]).toEpochDay();
        if (field == DAY_OF_WEEK) return (int) Math.floorMod(day + 4, 7L) + 1;
        if (field == DAY_OF_YEAR) return (int) (day - java.time.LocalDate.of(p[0], 1, 1).toEpochDay()) + 1;
        return p[slot(field)];
    }

    public void set(int field, int value) {
        int[] p = parts();
        if (field == HOUR) p[3] = p[3] / 12 * 12 + value;
        else if (field == AM_PM) p[3] = p[3] % 12 + value * 12;
        else p[slot(field)] = value;
        settle();
    }

    public final void set(int year, int month, int day) {
        int[] p = parts();
        p[0] = year;
        p[1] = month;
        p[2] = day;
        settle();
    }

    public final void set(int year, int month, int day, int hour, int minute) {
        set(year, month, day);
        int[] p = parts();
        p[3] = hour;
        p[4] = minute;
        settle();
    }

    public final void set(int year, int month, int day, int hour, int minute, int second) {
        set(year, month, day, hour, minute);
        set(SECOND, second);
    }

    public void add(int field, int amount) {
        ChronoUnit unit;
        switch (field) {
            case YEAR: unit = ChronoUnit.YEARS; break;
            case MONTH: unit = ChronoUnit.MONTHS; break;
            case WEEK_OF_YEAR:
            case WEEK_OF_MONTH: unit = ChronoUnit.WEEKS; break;
            case DAY_OF_MONTH:
            case DAY_OF_YEAR:
            case DAY_OF_WEEK: unit = ChronoUnit.DAYS; break;
            case HOUR:
            case HOUR_OF_DAY: unit = ChronoUnit.HOURS; break;
            case MINUTE: unit = ChronoUnit.MINUTES; break;
            case SECOND: unit = ChronoUnit.SECONDS; break;
            case MILLISECOND: unit = ChronoUnit.MILLIS; break;
            default: throw new IllegalArgumentException("Calendar field " + field);
        }
        setTimeInMillis(Instant.ofEpochMilli(millis).atZone(zone.toZoneId()).plus(amount, unit).toInstant().toEpochMilli());
    }

    public final Date getTime() {
        return new Date(millis);
    }

    public final void setTime(Date at) {
        setTimeInMillis(at.getTime());
    }

    public long getTimeInMillis() {
        return millis;
    }

    public void setTimeInMillis(long at) {
        millis = at;
        parts = null;
    }

    public TimeZone getTimeZone() {
        return zone;
    }

    public void setTimeZone(TimeZone zone) {
        this.zone = zone;
        parts = null;
    }

    public void setLenient(boolean lenient) {
    }

    public final void clear() {
        parts = new int[] {1970, 0, 1, 0, 0, 0, 0};
        settle();
    }

    public final void clear(int field) {
        set(field, field == DAY_OF_MONTH ? 1 : field == YEAR ? 1970 : 0);
    }

    public int getActualMaximum(int field) {
        if (field == DAY_OF_MONTH) return java.time.LocalDate.of(get(YEAR), get(MONTH) + 1, 1).plusMonths(1).minusDays(1).getDayOfMonth();
        throw new IllegalArgumentException("Calendar field " + field);
    }

    public boolean before(Object o) {
        return o instanceof Calendar && millis < ((Calendar) o).millis;
    }

    public boolean after(Object o) {
        return o instanceof Calendar && millis > ((Calendar) o).millis;
    }

    public int compareTo(Calendar o) {
        return Long.compare(millis, o.millis);
    }

    public Object clone() {
        GregorianCalendar out = new GregorianCalendar(zone);
        out.setTimeInMillis(millis);
        return out;
    }
}
