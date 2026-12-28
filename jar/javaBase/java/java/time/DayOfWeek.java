package java.time;

import java.time.format.TextStyle;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalField;
import java.util.Locale;

public enum DayOfWeek implements TemporalAccessor {
    MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY;

    public static DayOfWeek of(int day) {
        if (day < 1 || day > 7) throw new DateTimeException("Invalid value for DayOfWeek: " + day);
        return values()[day - 1];
    }

    public static DayOfWeek from(TemporalAccessor from) {
        return from instanceof DayOfWeek ? (DayOfWeek) from : of(from.get(ChronoField.DAY_OF_WEEK));
    }

    public int getValue() {
        return ordinal() + 1;
    }

    public String getDisplayName(TextStyle style, Locale locale) {
        return DatePattern.nameOf("day", ordinal(), style, locale);
    }

    public DayOfWeek plus(long days) {
        return values()[(int) Math.floorMod(ordinal() + days, 7L)];
    }

    public DayOfWeek minus(long days) {
        return plus(-(days % 7));
    }

    public long getLong(TemporalField field) {
        if (field == ChronoField.DAY_OF_WEEK) return getValue();
        throw ChronoField.missing(field);
    }
}
