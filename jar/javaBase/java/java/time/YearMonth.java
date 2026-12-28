package java.time;

import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalField;

public final class YearMonth implements TemporalAccessor, Comparable<YearMonth> {
    private final int year;
    private final int month;

    private YearMonth(int year, int month) {
        this.year = year;
        this.month = month;
    }

    public static YearMonth of(int year, int month) {
        return new YearMonth(year, Month.of(month).getValue());
    }

    public static YearMonth of(int year, Month month) {
        return new YearMonth(year, month.getValue());
    }

    public static YearMonth from(TemporalAccessor from) {
        return of(from.get(ChronoField.YEAR), from.get(ChronoField.MONTH_OF_YEAR));
    }

    public static YearMonth now() {
        return from(LocalDate.now());
    }

    public static YearMonth now(ZoneId zone) {
        return from(LocalDate.now(zone));
    }

    public static YearMonth parse(CharSequence text) {
        LocalDate day = LocalDate.parse(text + "-01");
        return new YearMonth(day.getYear(), day.getMonthValue());
    }

    public static YearMonth parse(CharSequence text, java.time.format.DateTimeFormatter format) {
        return format.parse(text, YearMonth::from);
    }

    public int getYear() {
        return year;
    }

    public int getMonthValue() {
        return month;
    }

    public Month getMonth() {
        return Month.of(month);
    }

    public int lengthOfMonth() {
        return LocalDate.length(year, month);
    }

    public LocalDate atDay(int day) {
        return LocalDate.of(year, month, day);
    }

    public LocalDate atEndOfMonth() {
        return atDay(lengthOfMonth());
    }

    public YearMonth plusMonths(long months) {
        return from(atDay(1).plusMonths(months));
    }

    public YearMonth minusMonths(long months) {
        return plusMonths(-months);
    }

    public YearMonth plusYears(long years) {
        return plusMonths(years * 12);
    }

    public YearMonth minusYears(long years) {
        return plusMonths(-years * 12);
    }

    public String format(java.time.format.DateTimeFormatter format) {
        return format.format(this);
    }

    public long getLong(TemporalField field) {
        if (field == ChronoField.YEAR || field == ChronoField.YEAR_OF_ERA) return year;
        if (field == ChronoField.MONTH_OF_YEAR) return month;
        if (field == ChronoField.PROLEPTIC_MONTH) return year * 12L + month - 1;
        throw ChronoField.missing(field);
    }

    public int compareTo(YearMonth o) {
        return year != o.year ? year - o.year : month - o.month;
    }

    public boolean isAfter(YearMonth o) {
        return compareTo(o) > 0;
    }

    public boolean isBefore(YearMonth o) {
        return compareTo(o) < 0;
    }

    public boolean equals(Object o) {
        return o instanceof YearMonth && compareTo((YearMonth) o) == 0;
    }

    public int hashCode() {
        return year ^ month << 27;
    }

    public String toString() {
        return String.format("%04d-%02d", year, month);
    }
}
