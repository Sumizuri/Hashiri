package java.time.format;

import java.text.ParsePosition;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalQuery;
import java.util.Locale;

public final class DateTimeFormatter {
    public static final DateTimeFormatter ISO_LOCAL_DATE = ofPattern("uuuu-MM-dd", Locale.ROOT);
    public static final DateTimeFormatter ISO_LOCAL_TIME = new DateTimeFormatterBuilder().appendPattern("HH:mm[:ss").appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true).appendPattern("]").toFormatter(Locale.ROOT);
    public static final DateTimeFormatter ISO_LOCAL_DATE_TIME = any().append(ISO_LOCAL_DATE).appendLiteral('T').append(ISO_LOCAL_TIME).toFormatter(Locale.ROOT);
    public static final DateTimeFormatter ISO_OFFSET_DATE_TIME = any().append(ISO_LOCAL_DATE_TIME).parseLenient().appendOffsetId().parseStrict().toFormatter(Locale.ROOT);
    public static final DateTimeFormatter ISO_OFFSET_DATE = any().append(ISO_LOCAL_DATE).appendOffsetId().toFormatter(Locale.ROOT);
    public static final DateTimeFormatter ISO_OFFSET_TIME = any().append(ISO_LOCAL_TIME).appendOffsetId().toFormatter(Locale.ROOT);
    public static final DateTimeFormatter ISO_ZONED_DATE_TIME = region(any().append(ISO_OFFSET_DATE_TIME));
    public static final DateTimeFormatter ISO_DATE_TIME = region(any().append(ISO_LOCAL_DATE_TIME).optionalStart().appendOffsetId());
    public static final DateTimeFormatter ISO_DATE = any().append(ISO_LOCAL_DATE).optionalStart().appendOffsetId().toFormatter(Locale.ROOT);
    public static final DateTimeFormatter ISO_TIME = any().append(ISO_LOCAL_TIME).optionalStart().appendOffsetId().toFormatter(Locale.ROOT);
    public static final DateTimeFormatter ISO_INSTANT = any().appendInstant().toFormatter(Locale.ROOT);
    public static final DateTimeFormatter BASIC_ISO_DATE = any().appendPattern("uuuuMMdd").optionalStart().appendOffset("+HHMMss", "Z").toFormatter(Locale.ROOT);
    public static final DateTimeFormatter RFC_1123_DATE_TIME = any().parseLenient().appendPattern("[EEE, ]").appendValue(ChronoField.DAY_OF_MONTH, 1, 2, SignStyle.NOT_NEGATIVE).appendPattern(" MMM ").appendValue(ChronoField.YEAR, 4).appendPattern(" HH:mm[:ss] ").appendOffset("+HHMM", "GMT").toFormatter(Locale.ENGLISH);
    final Piece.Group parts;
    private final Locale locale;
    private final ZoneId zone;

    DateTimeFormatter(Piece.Group parts, Locale locale, ZoneId zone) {
        this.parts = parts;
        this.locale = locale;
        this.zone = zone;
    }

    private static DateTimeFormatterBuilder any() {
        return new DateTimeFormatterBuilder().parseCaseInsensitive();
    }

    private static DateTimeFormatter region(DateTimeFormatterBuilder made) {
        return made.optionalStart().appendLiteral('[').parseCaseSensitive().appendZoneRegionId().appendLiteral(']').toFormatter(Locale.ROOT);
    }

    public static DateTimeFormatter ofPattern(String text) {
        return ofPattern(text, Locale.getDefault());
    }

    public static DateTimeFormatter ofPattern(String text, Locale locale) {
        return new DateTimeFormatterBuilder().appendPattern(text).toFormatter(locale);
    }

    private static final String[] DAYS = {"EEEE, MMMM d, y", "MMMM d, y", "MMM d, y", "M/d/yy"};
    private static final String[] TIMES = {"h:mm:ss a z", "h:mm:ss a z", "h:mm:ss a", "h:mm a"};

    public static DateTimeFormatter ofLocalizedDate(FormatStyle style) {
        return ofPattern(DAYS[style.ordinal()]);
    }

    public static DateTimeFormatter ofLocalizedTime(FormatStyle style) {
        return ofPattern(TIMES[style.ordinal()]);
    }

    public static DateTimeFormatter ofLocalizedDateTime(FormatStyle style) {
        return ofLocalizedDateTime(style, style);
    }

    public static DateTimeFormatter ofLocalizedDateTime(FormatStyle day, FormatStyle time) {
        return ofPattern(DAYS[day.ordinal()] + ", " + TIMES[time.ordinal()]);
    }

    public DateTimeFormatter withLocale(Locale locale) {
        return new DateTimeFormatter(parts, locale, zone);
    }

    public DateTimeFormatter localizedBy(Locale locale) {
        return withLocale(locale);
    }

    public DateTimeFormatter withZone(ZoneId zone) {
        return new DateTimeFormatter(parts, locale, zone);
    }

    public DateTimeFormatter withResolverStyle(ResolverStyle style) {
        return this;
    }

    public ZoneId getZone() {
        return zone;
    }

    public Locale getLocale() {
        return locale;
    }

    public String format(TemporalAccessor from) {
        StringBuilder out = new StringBuilder();
        formatTo(from, out);
        return out.toString();
    }

    private void formatTo(TemporalAccessor from, StringBuilder out) {
        boolean moment = zone != null && from.isSupported(ChronoField.INSTANT_SECONDS);
        parts.write(moment ? ZonedDateTime.ofInstant(Instant.from(from), zone) : from, locale, out);
    }

    public void formatTo(TemporalAccessor from, Appendable out) {
        try {
            out.append(format(from));
        } catch (java.io.IOException failed) {
            throw new DateTimeException(failed.getMessage(), failed);
        }
    }

    public TemporalAccessor parse(CharSequence from) {
        String text = from.toString();
        Piece.Reading in = new Piece.Reading(text, locale);
        int end = parts.read(in, 0);
        if (end < 0) throw new DateTimeParseException("Text '" + text + "' could not be parsed at index " + in.wrongAt, text, in.wrongAt);
        if (end < text.length()) throw new DateTimeParseException("Text '" + text + "' could not be parsed, unparsed text found at index " + end, text, end);
        try {
            in.out.settle(zone);
        } catch (DateTimeException wrong) {
            throw new DateTimeParseException("Text '" + text + "' could not be parsed: " + wrong.getMessage(), text, 0, wrong);
        }
        return in.out;
    }

    public TemporalAccessor parse(CharSequence from, ParsePosition position) {
        String text = from.toString();
        Piece.Reading in = new Piece.Reading(text, locale);
        int end = parts.read(in, position.getIndex());
        if (end < 0) {
            position.setErrorIndex(in.wrongAt);
            throw new DateTimeParseException("Text '" + text + "' could not be parsed at index " + in.wrongAt, text, in.wrongAt);
        }
        position.setIndex(end);
        in.out.settle(zone);
        return in.out;
    }

    public <T> T parse(CharSequence text, TemporalQuery<T> query) {
        TemporalAccessor found = parse(text);
        try {
            return query.queryFrom(found);
        } catch (DateTimeException wrong) {
            throw new DateTimeParseException("Text '" + text + "' could not be parsed: " + wrong.getMessage(), text, 0, wrong);
        }
    }

    public TemporalAccessor parseBest(CharSequence text, TemporalQuery<?>... queries) {
        TemporalAccessor found = parse(text);
        for (TemporalQuery<?> query : queries) {
            try {
                return (TemporalAccessor) query.queryFrom(found);
            } catch (DateTimeException next) {
                continue;
            }
        }
        throw new DateTimeParseException("Text '" + text + "' could not be parsed: Unable to convert parsed text using any of the specified queries", text, 0);
    }
}
