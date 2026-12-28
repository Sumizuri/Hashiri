package java.time;

import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalField;

public final class MonthDay implements TemporalAccessor, Comparable<MonthDay> {
    private final int month;
    private final int day;

    private MonthDay(int month, int day) {
        this.month = month;
        this.day = day;
    }

    public static MonthDay of(int month, int day) {
        if (day < 1 || day > Month.of(month).maxLength()) throw new DateTimeException("Illegal value for DayOfMonth field, value " + day + " is not valid for month " + Month.of(month));
        return new MonthDay(month, day);
    }

    public static MonthDay of(Month month, int day) {
        return of(month.getValue(), day);
    }

    public static MonthDay from(TemporalAccessor from) {
        return of(from.get(ChronoField.MONTH_OF_YEAR), from.get(ChronoField.DAY_OF_MONTH));
    }

    public static MonthDay now() {
        return from(LocalDate.now());
    }

    public static MonthDay now(ZoneId zone) {
        return from(LocalDate.now(zone));
    }

    public static MonthDay parse(CharSequence text, java.time.format.DateTimeFormatter format) {
        return format.parse(text, MonthDay::from);
    }

    public LocalDate atYear(int year) {
        return LocalDate.of(year, month, Math.min(day, LocalDate.length(year, month)));
    }

    public int getMonthValue() {
        return month;
    }

    public Month getMonth() {
        return Month.of(month);
    }

    public int getDayOfMonth() {
        return day;
    }

    public long getLong(TemporalField field) {
        if (field == ChronoField.MONTH_OF_YEAR) return month;
        if (field == ChronoField.DAY_OF_MONTH) return day;
        throw ChronoField.missing(field);
    }

    public int compareTo(MonthDay o) {
        return month != o.month ? month - o.month : day - o.day;
    }

    public boolean isAfter(MonthDay o) {
        return compareTo(o) > 0;
    }

    public boolean isBefore(MonthDay o) {
        return compareTo(o) < 0;
    }

    public boolean equals(Object o) {
        return o instanceof MonthDay && compareTo((MonthDay) o) == 0;
    }

    public int hashCode() {
        return (month << 6) + day;
    }

    public String toString() {
        return String.format("--%02d-%02d", month, day);
    }
}
