package java.time;

import java.time.format.TextStyle;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalField;
import java.util.Locale;

public enum Month implements TemporalAccessor {
    JANUARY, FEBRUARY, MARCH, APRIL, MAY, JUNE, JULY, AUGUST, SEPTEMBER, OCTOBER, NOVEMBER, DECEMBER;

    public static Month of(int month) {
        if (month < 1 || month > 12) throw new DateTimeException("Invalid value for MonthOfYear: " + month);
        return values()[month - 1];
    }

    public static Month from(TemporalAccessor from) {
        return from instanceof Month ? (Month) from : of(from.get(ChronoField.MONTH_OF_YEAR));
    }

    public int getValue() {
        return ordinal() + 1;
    }

    public String getDisplayName(TextStyle style, Locale locale) {
        return DatePattern.nameOf("month", ordinal(), style, locale);
    }

    public Month plus(long months) {
        return values()[(int) Math.floorMod(ordinal() + months, 12L)];
    }

    public Month minus(long months) {
        return plus(-(months % 12));
    }

    public int length(boolean leap) {
        return this == FEBRUARY && leap ? 29 : LocalDate.length(1970, getValue());
    }

    public int maxLength() {
        return length(true);
    }

    public long getLong(TemporalField field) {
        if (field == ChronoField.MONTH_OF_YEAR) return getValue();
        throw ChronoField.missing(field);
    }
}
