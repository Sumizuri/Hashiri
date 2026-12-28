package java.time.format;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalField;

// What a formatter read out of a text. Only the parts that were there can be asked for.
public final class Parsed implements TemporalAccessor {
    private long[] values = new long[ChronoField.values().length];
    private boolean[] known = new boolean[values.length];
    ZoneId zone;
    private LocalDate day;
    private long clock = -1;

    Object[] keep() {
        return new Object[] {values.clone(), known.clone(), zone};
    }

    void restore(Object[] kept) {
        values = (long[]) kept[0];
        known = (boolean[]) kept[1];
        zone = (ZoneId) kept[2];
    }

    public ZoneId zone() {
        return zone;
    }

    // False when the text says two different things about the same part.
    boolean set(TemporalField field, long value) {
        if (!(field instanceof ChronoField)) return true;
        int i = ((ChronoField) field).ordinal();
        if (known[i] && values[i] != value) return false;
        values[i] = value;
        known[i] = true;
        return true;
    }

    boolean has(ChronoField field) {
        return known[field.ordinal()];
    }

    private long value(ChronoField field) {
        return values[field.ordinal()];
    }

    private long checked(ChronoField field, long usual, long low, long high) {
        if (!has(field)) return usual;
        long value = value(field);
        if (value < low || value > high) throw new DateTimeException("Invalid value for " + field + " (valid values " + low + " - " + high + "): " + value);
        return value;
    }

    // Puts the single parts together to a day and a time of day, as far as they reach.
    void settle(ZoneId usual) {
        if (zone == null) zone = has(ChronoField.OFFSET_SECONDS) ? ZoneOffset.ofTotalSeconds((int) value(ChronoField.OFFSET_SECONDS)) : usual;
        if (has(ChronoField.INSTANT_SECONDS)) {
            long at = value(ChronoField.INSTANT_SECONDS) * 1000 + value(ChronoField.NANO_OF_SECOND) / 1000000;
            long local = at + (zone == null ? 0 : zone.offsetAt(at));
            day = LocalDate.ofEpochDay(Math.floorDiv(local, 86400000L));
            clock = Math.floorMod(local, 86400000L);
            return;
        }
        if (!has(ChronoField.YEAR) && has(ChronoField.YEAR_OF_ERA)) set(ChronoField.YEAR, value(ChronoField.ERA) == 0 && has(ChronoField.ERA) ? 1 - value(ChronoField.YEAR_OF_ERA) : value(ChronoField.YEAR_OF_ERA));
        long month = checked(ChronoField.MONTH_OF_YEAR, 1, 1, 12);
        long inMonth = checked(ChronoField.DAY_OF_MONTH, 1, 1, 31);
        long hour = checked(ChronoField.HOUR_OF_DAY, -1, 0, 24);
        if (has(ChronoField.CLOCK_HOUR_OF_DAY)) hour = checked(ChronoField.CLOCK_HOUR_OF_DAY, 0, 1, 24) % 24;
        long half = has(ChronoField.HOUR_OF_AMPM) ? checked(ChronoField.HOUR_OF_AMPM, 0, 0, 11) : has(ChronoField.CLOCK_HOUR_OF_AMPM) ? checked(ChronoField.CLOCK_HOUR_OF_AMPM, 0, 1, 12) % 12 : -1;
        if (hour < 0 && half >= 0 && has(ChronoField.AMPM_OF_DAY)) hour = half + value(ChronoField.AMPM_OF_DAY) * 12;
        long minute = checked(ChronoField.MINUTE_OF_HOUR, 0, 0, 59);
        long second = checked(ChronoField.SECOND_OF_MINUTE, 0, 0, 59);
        long milli = has(ChronoField.MILLI_OF_SECOND) ? value(ChronoField.MILLI_OF_SECOND) : value(ChronoField.NANO_OF_SECOND) / 1000000;
        if (hour >= 0) clock = ((hour * 60 + minute) * 60 + second) * 1000 + milli;
        else if (has(ChronoField.SECOND_OF_DAY)) clock = value(ChronoField.SECOND_OF_DAY) * 1000 + milli;
        else if (has(ChronoField.MILLI_OF_DAY)) clock = value(ChronoField.MILLI_OF_DAY);
        else if (has(ChronoField.NANO_OF_DAY)) clock = value(ChronoField.NANO_OF_DAY) / 1000000;
        if (has(ChronoField.EPOCH_DAY)) day = LocalDate.ofEpochDay(value(ChronoField.EPOCH_DAY));
        else if (has(ChronoField.YEAR)) {
            int year = (int) value(ChronoField.YEAR);
            if (has(ChronoField.MONTH_OF_YEAR) && has(ChronoField.DAY_OF_MONTH)) day = LocalDate.of(year, (int) month, 1).plusDays(Math.min(inMonth, LocalDate.of(year, (int) month, 1).lengthOfMonth()) - 1);
            else if (has(ChronoField.DAY_OF_YEAR)) day = LocalDate.ofYearDay(year, (int) checked(ChronoField.DAY_OF_YEAR, 1, 1, 366));
        }
        if (day != null && has(ChronoField.DAY_OF_WEEK) && day.getDayOfWeek().getValue() != value(ChronoField.DAY_OF_WEEK)) throw new DateTimeException("Conflict found: the day of the week differs from " + day);
        if (clock == 86400000L) {
            clock = 0;
            if (day != null) day = day.plusDays(1);
        } else if (clock > 86400000L) throw new DateTimeException("Invalid value for HourOfDay: 24");
    }

    public long getLong(TemporalField field) {
        if (!(field instanceof ChronoField)) return field.getFrom(this);
        ChronoField wanted = (ChronoField) field;
        if (wanted == ChronoField.OFFSET_SECONDS && zone instanceof ZoneOffset) return ((ZoneOffset) zone).getTotalSeconds();
        if (wanted == ChronoField.INSTANT_SECONDS && day != null && clock >= 0 && zone != null) {
            long local = day.toEpochDay() * 86400000L + clock;
            return Math.floorDiv(local - zone.offsetOfLocal(local), 1000L);
        }
        if (wanted.isDateBased() && day != null) return day.getLong(wanted);
        if (wanted.isTimeBased() && clock >= 0) return wanted.of(clock);
        if (has(wanted)) return value(wanted);
        throw ChronoField.missing(field);
    }

    public String toString() {
        return "{}," + (zone == null ? "ISO" : "ISO," + zone) + (day == null ? "" : " resolved to " + day);
    }
}
