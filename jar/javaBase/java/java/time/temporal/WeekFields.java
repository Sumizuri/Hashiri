package java.time.temporal;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Locale;

// Weeks by the day they start with, and how much of the first one has to be in the year.
public final class WeekFields {
    public static final WeekFields ISO = new WeekFields(DayOfWeek.MONDAY, 4);
    public static final WeekFields SUNDAY_START = new WeekFields(DayOfWeek.SUNDAY, 1);
    private final DayOfWeek first;
    private final int least;

    private WeekFields(DayOfWeek first, int least) {
        this.first = first;
        this.least = least;
    }

    public static WeekFields of(DayOfWeek first, int least) {
        return new WeekFields(first, least);
    }

    public static WeekFields of(Locale locale) {
        String country = locale.getCountry();
        return country.equals("US") || country.equals("CA") || country.equals("JP") || country.equals("KR") || country.equals("BR") ? SUNDAY_START : ISO;
    }

    public DayOfWeek getFirstDayOfWeek() {
        return first;
    }

    public int getMinimalDaysInFirstWeek() {
        return least;
    }

    private long day(TemporalAccessor from) {
        return Math.floorMod(from.getLong(ChronoField.DAY_OF_WEEK) - first.getValue(), 7L) + 1;
    }

    public TemporalField dayOfWeek() {
        return this::day;
    }

    public TemporalField weekOfYear() {
        return from -> week(from, from.getLong(ChronoField.DAY_OF_YEAR));
    }

    public TemporalField weekOfMonth() {
        return from -> week(from, from.getLong(ChronoField.DAY_OF_MONTH));
    }

    public TemporalField weekOfWeekBasedYear() {
        return from -> {
            LocalDate day = LocalDate.ofEpochDay(from.getLong(ChronoField.EPOCH_DAY));
            long week = week(day, day.getDayOfYear());
            if (week == 0) return week(LocalDate.of(day.getYear() - 1, 12, 31), LocalDate.of(day.getYear() - 1, 12, 31).getDayOfYear());
            LocalDate next = LocalDate.of(day.getYear() + 1, 1, 1);
            boolean later = next.toEpochDay() - day.toEpochDay() < 7 && week(next, 1) == 1 && day.toEpochDay() >= next.toEpochDay() - (day(next) - 1);
            return later ? 1 : week;
        };
    }

    private long week(TemporalAccessor from, long at) {
        long before = Math.floorMod(day(from) - at, 7L);
        return (at - 1 + before) / 7 + (7 - before >= least ? 1 : 0);
    }
}
