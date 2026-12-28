package java.time.temporal;

import java.time.LocalDate;

public enum ChronoField implements TemporalField {
    NANO_OF_SECOND, NANO_OF_DAY, MICRO_OF_SECOND, MICRO_OF_DAY, MILLI_OF_SECOND, MILLI_OF_DAY, SECOND_OF_MINUTE, SECOND_OF_DAY, MINUTE_OF_HOUR, MINUTE_OF_DAY,
    HOUR_OF_AMPM, CLOCK_HOUR_OF_AMPM, HOUR_OF_DAY, CLOCK_HOUR_OF_DAY, AMPM_OF_DAY, DAY_OF_WEEK, DAY_OF_MONTH, DAY_OF_YEAR, EPOCH_DAY, MONTH_OF_YEAR,
    PROLEPTIC_MONTH, YEAR_OF_ERA, YEAR, ERA, INSTANT_SECONDS, OFFSET_SECONDS;

    public long getFrom(TemporalAccessor from) {
        return from.getLong(this);
    }

    public boolean isDateBased() {
        return ordinal() >= DAY_OF_WEEK.ordinal() && ordinal() <= ERA.ordinal();
    }

    public boolean isTimeBased() {
        return ordinal() < DAY_OF_WEEK.ordinal();
    }

    // Reads this out of a clock time counted as if it were Greenwich time.
    public long of(long local) {
        long inDay = Math.floorMod(local, 86400000L);
        LocalDate day = isDateBased() ? LocalDate.ofEpochDay(Math.floorDiv(local, 86400000L)) : null;
        switch (this) {
            case NANO_OF_SECOND: return inDay % 1000 * 1000000;
            case NANO_OF_DAY: return inDay * 1000000;
            case MICRO_OF_SECOND: return inDay % 1000 * 1000;
            case MICRO_OF_DAY: return inDay * 1000;
            case MILLI_OF_SECOND: return inDay % 1000;
            case MILLI_OF_DAY: return inDay;
            case SECOND_OF_MINUTE: return inDay / 1000 % 60;
            case SECOND_OF_DAY: return inDay / 1000;
            case MINUTE_OF_HOUR: return inDay / 60000 % 60;
            case MINUTE_OF_DAY: return inDay / 60000;
            case HOUR_OF_AMPM: return inDay / 3600000 % 12;
            case CLOCK_HOUR_OF_AMPM: return (inDay / 3600000 + 11) % 12 + 1;
            case HOUR_OF_DAY: return inDay / 3600000;
            case CLOCK_HOUR_OF_DAY: return (inDay / 3600000 + 23) % 24 + 1;
            case AMPM_OF_DAY: return inDay / 43200000;
            case DAY_OF_WEEK: return Math.floorMod(day.toEpochDay() + 3, 7L) + 1;
            case DAY_OF_MONTH: return day.getDayOfMonth();
            case DAY_OF_YEAR: return day.getDayOfYear();
            case EPOCH_DAY: return day.toEpochDay();
            case MONTH_OF_YEAR: return day.getMonthValue();
            case PROLEPTIC_MONTH: return day.getYear() * 12L + day.getMonthValue() - 1;
            case YEAR_OF_ERA:
            case YEAR: return day.getYear();
            case ERA: return 1;
            default: throw missing(this);
        }
    }

    public static UnsupportedTemporalTypeException missing(TemporalField field) {
        return new UnsupportedTemporalTypeException("Unsupported field: " + field);
    }
}
