package java.time;

import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalField;

public final class Year implements TemporalAccessor, Comparable<Year> {
    private final int year;

    private Year(int year) {
        this.year = year;
    }

    public static Year of(int year) {
        return new Year(year);
    }

    public static Year now() {
        return new Year(LocalDate.now().getYear());
    }

    public static Year now(ZoneId zone) {
        return new Year(LocalDate.now(zone).getYear());
    }

    public static Year from(TemporalAccessor from) {
        return new Year(from.get(ChronoField.YEAR));
    }

    public static boolean isLeap(long year) {
        return LocalDate.length((int) year, 2) == 29;
    }

    public boolean isLeap() {
        return isLeap(year);
    }

    public int length() {
        return isLeap() ? 366 : 365;
    }

    public int getValue() {
        return year;
    }

    public LocalDate atDay(int day) {
        return LocalDate.of(year, 1, 1).plusDays(day - 1);
    }

    public Year plusYears(long years) {
        return new Year((int) (year + years));
    }

    public Year minusYears(long years) {
        return new Year((int) (year - years));
    }

    public long getLong(TemporalField field) {
        if (field == ChronoField.YEAR || field == ChronoField.YEAR_OF_ERA) return year;
        throw ChronoField.missing(field);
    }

    public int compareTo(Year o) {
        return year - o.year;
    }

    public boolean equals(Object o) {
        return o instanceof Year && ((Year) o).year == year;
    }

    public int hashCode() {
        return year;
    }

    public String toString() {
        return Integer.toString(year);
    }
}
