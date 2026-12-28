package java.text;

import java.util.Locale;

public abstract class NumberFormat extends Format {
    public abstract String format(double value);

    public abstract String format(long value);

    public abstract Number parse(String text) throws ParseException;

    public abstract void setMaximumFractionDigits(int count);

    public abstract void setMinimumFractionDigits(int count);

    public abstract void setMinimumIntegerDigits(int count);

    public abstract void setGroupingUsed(boolean used);

    public abstract void setRoundingMode(java.math.RoundingMode mode);

    String text(Object value) {
        if (value instanceof java.math.BigDecimal) return ((DecimalFormat) this).write((java.math.BigDecimal) value);
        if (value instanceof Long || value instanceof Integer || value instanceof Short || value instanceof Byte) return format(((Number) value).longValue());
        if (value instanceof Number) return format(((Number) value).doubleValue());
        throw new IllegalArgumentException("Cannot format given Object as a Number");
    }

    public static NumberFormat getInstance() {
        return getInstance(Locale.getDefault());
    }

    public static NumberFormat getInstance(Locale locale) {
        return new DecimalFormat("#,##0.###", new DecimalFormatSymbols(locale));
    }

    public static NumberFormat getNumberInstance() {
        return getInstance();
    }

    public static NumberFormat getNumberInstance(Locale locale) {
        return getInstance(locale);
    }

    public static NumberFormat getIntegerInstance() {
        return getIntegerInstance(Locale.getDefault());
    }

    public static NumberFormat getIntegerInstance(Locale locale) {
        return new DecimalFormat("#,##0", new DecimalFormatSymbols(locale));
    }

    public static NumberFormat getPercentInstance() {
        return getPercentInstance(Locale.getDefault());
    }

    public static NumberFormat getPercentInstance(Locale locale) {
        return new DecimalFormat("#,##0%", new DecimalFormatSymbols(locale));
    }
}
