package java.time.temporal;

import java.time.Duration;
import java.time.LocalDateTime;

public enum ChronoUnit implements TemporalUnit {
    NANOS(0, 0), MICROS(0, 0), MILLIS(1, 0), SECONDS(1000, 0), MINUTES(60000, 0), HOURS(3600000, 0), HALF_DAYS(43200000, 0), DAYS(86400000, 0), WEEKS(604800000, 0), MONTHS(0, 1), YEARS(0, 12), DECADES(0, 120), CENTURIES(0, 1200), MILLENNIA(0, 12000), ERAS(0, 1200000000), FOREVER(0, 1200000000);

    public final long millis;
    public final int months;

    ChronoUnit(long millis, int months) {
        this.millis = millis;
        this.months = months;
    }

    // The start of the hour, day or other unit a moment is in.
    public long cut(long at) {
        if (months > 0 || this == WEEKS) throw new UnsupportedTemporalTypeException("Unit is too large to be used for truncation");
        return millis <= 1 ? at : Math.floorDiv(at, millis) * millis;
    }

    public long between(Temporal from, Temporal to) {
        if (months > 0) {
            LocalDateTime a = LocalDateTime.from(from.isSupported(ChronoField.MILLI_OF_DAY) ? from : ((java.time.LocalDate) from).atStartOfDay());
            LocalDateTime b = LocalDateTime.from(to.isSupported(ChronoField.MILLI_OF_DAY) ? to : ((java.time.LocalDate) to).atStartOfDay());
            // A month is over once the day and the time of the start are reached again.
            long start = a.getLong(ChronoField.MILLI_OF_DAY);
            long end = b.getLong(ChronoField.MILLI_OF_DAY);
            if (b.isAfter(a) && end < start) b = b.plusDays(-1);
            else if (b.isBefore(a) && end > start) b = b.plusDays(1);
            long count = b.getLong(ChronoField.PROLEPTIC_MONTH) * 32 + b.getDayOfMonth() - a.getLong(ChronoField.PROLEPTIC_MONTH) * 32 - a.getDayOfMonth();
            return count / 32 / months;
        }
        if (from instanceof java.time.LocalDate) {
            if (millis < 86400000L) throw new UnsupportedTemporalTypeException("Unsupported unit: " + this);
            return (((java.time.LocalDate) to).toEpochDay() - ((java.time.LocalDate) from).toEpochDay()) / (millis / 86400000L);
        }
        long gap = Duration.between(from, to).toMillis();
        return this == NANOS ? gap * 1000000 : this == MICROS ? gap * 1000 : gap / millis;
    }

    public Duration getDuration() {
        return Duration.ofMillis(months > 0 ? months * 2629746000L : millis);
    }
}
