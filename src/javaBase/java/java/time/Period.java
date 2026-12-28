package java.time;

import java.time.temporal.ChronoUnit;
import java.time.temporal.Temporal;
import java.time.temporal.TemporalAmount;

public final class Period implements TemporalAmount {
    public static final Period ZERO = new Period(0, 0, 0);
    private final int years;
    private final int months;
    private final int days;

    private Period(int years, int months, int days) {
        this.years = years;
        this.months = months;
        this.days = days;
    }

    public static Period of(int years, int months, int days) {
        return new Period(years, months, days);
    }

    public static Period ofDays(int n) {
        return new Period(0, 0, n);
    }

    public static Period ofWeeks(int n) {
        return new Period(0, 0, n * 7);
    }

    public static Period ofMonths(int n) {
        return new Period(0, n, 0);
    }

    public static Period ofYears(int n) {
        return new Period(n, 0, 0);
    }

    public static Period between(LocalDate from, LocalDate to) {
        long months = ChronoUnit.MONTHS.between(from, to);
        return new Period((int) (months / 12), (int) (months % 12), (int) (to.toEpochDay() - from.plusMonths(months).toEpochDay()));
    }

    public int getYears() {
        return years;
    }

    public int getMonths() {
        return months;
    }

    public int getDays() {
        return days;
    }

    public long toTotalMonths() {
        return years * 12L + months;
    }

    public Temporal addTo(Temporal to) {
        return to.plus(toTotalMonths(), ChronoUnit.MONTHS).plus(days, ChronoUnit.DAYS);
    }

    public Temporal subtractFrom(Temporal from) {
        return from.plus(-toTotalMonths(), ChronoUnit.MONTHS).plus(-days, ChronoUnit.DAYS);
    }

    public boolean equals(Object o) {
        return o instanceof Period && ((Period) o).years == years && ((Period) o).months == months && ((Period) o).days == days;
    }

    public int hashCode() {
        return years + (months << 8) + (days << 16);
    }

    public String toString() {
        return "P" + (years == 0 ? "" : years + "Y") + (months == 0 ? "" : months + "M") + (days == 0 && toTotalMonths() != 0 ? "" : days + "D");
    }
}
