package java.time.format;

import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalField;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;

public final class DateTimeFormatterBuilder {
    // The open groups, the innermost one last.
    private final ArrayList<ArrayList<Piece>> open = new ArrayList<>();
    private int padding;
    private char with;

    public DateTimeFormatterBuilder() {
        open.add(new ArrayList<>());
    }

    private DateTimeFormatterBuilder add(Piece part) {
        if (padding > 0) part = new Piece.Padded(part, padding, with);
        padding = 0;
        open.get(open.size() - 1).add(part);
        return this;
    }

    public DateTimeFormatterBuilder parseCaseSensitive() {
        return add(new Piece.Mode('s'));
    }

    public DateTimeFormatterBuilder parseCaseInsensitive() {
        return add(new Piece.Mode('i'));
    }

    public DateTimeFormatterBuilder parseStrict() {
        return add(new Piece.Mode('t'));
    }

    public DateTimeFormatterBuilder parseLenient() {
        return add(new Piece.Mode('l'));
    }

    public DateTimeFormatterBuilder parseDefaulting(TemporalField field, long value) {
        return add(new Piece.Usual(field, value));
    }

    public DateTimeFormatterBuilder appendValue(TemporalField field) {
        return appendValue(field, 1, 19, SignStyle.NORMAL);
    }

    public DateTimeFormatterBuilder appendValue(TemporalField field, int width) {
        return appendValue(field, width, width, SignStyle.NOT_NEGATIVE);
    }

    public DateTimeFormatterBuilder appendValue(TemporalField field, int least, int most, SignStyle sign) {
        return add(new Piece.Digits(field, least, most, sign, 0));
    }

    public DateTimeFormatterBuilder appendValueReduced(TemporalField field, int width, int most, int base) {
        return add(new Piece.Digits(field, width, most, SignStyle.NOT_NEGATIVE, base));
    }

    public DateTimeFormatterBuilder appendFraction(TemporalField field, int least, int most, boolean point) {
        return add(new Piece.Fraction(least, most, point));
    }

    public DateTimeFormatterBuilder appendText(TemporalField field) {
        return appendText(field, TextStyle.FULL);
    }

    public DateTimeFormatterBuilder appendText(TemporalField field, TextStyle style) {
        return add(new Piece.Words(field, style, null));
    }

    public DateTimeFormatterBuilder appendText(TemporalField field, Map<Long, String> names) {
        return add(new Piece.Words(field, TextStyle.FULL, names));
    }

    public DateTimeFormatterBuilder appendInstant() {
        return add(new Piece.Moment());
    }

    public DateTimeFormatterBuilder appendInstant(int digits) {
        return appendInstant();
    }

    public DateTimeFormatterBuilder appendOffsetId() {
        return appendOffset("+HH:MM:ss", "Z");
    }

    public DateTimeFormatterBuilder appendOffset(String shape, String zero) {
        return add(new Piece.Offset(shape, zero));
    }

    public DateTimeFormatterBuilder appendLocalizedOffset(TextStyle style) {
        return appendLiteral("GMT").appendOffset(style == TextStyle.FULL ? "+HH:MM" : "+HH:mm", "");
    }

    public DateTimeFormatterBuilder appendZoneId() {
        return add(new Piece.Zone(false));
    }

    public DateTimeFormatterBuilder appendZoneRegionId() {
        return add(new Piece.Region());
    }

    public DateTimeFormatterBuilder appendZoneOrOffsetId() {
        return appendZoneId();
    }

    public DateTimeFormatterBuilder appendZoneText(TextStyle style) {
        return add(new Piece.Zone(true));
    }

    public DateTimeFormatterBuilder appendLiteral(char text) {
        return add(new Piece.Plain(String.valueOf(text)));
    }

    public DateTimeFormatterBuilder appendLiteral(String text) {
        return text.isEmpty() ? this : add(new Piece.Plain(text));
    }

    public DateTimeFormatterBuilder append(DateTimeFormatter format) {
        for (Piece part : format.parts.parts) add(part);
        return this;
    }

    public DateTimeFormatterBuilder appendOptional(DateTimeFormatter format) {
        return add(new Piece.Group(format.parts.parts, true));
    }

    public DateTimeFormatterBuilder padNext(int width) {
        return padNext(width, ' ');
    }

    public DateTimeFormatterBuilder padNext(int width, char with) {
        padding = width;
        this.with = with;
        return this;
    }

    public DateTimeFormatterBuilder optionalStart() {
        open.add(new ArrayList<>());
        return this;
    }

    public DateTimeFormatterBuilder optionalEnd() {
        if (open.size() == 1) throw new IllegalStateException("Cannot call optionalEnd() as there was no previous call to optionalStart()");
        return add(new Piece.Group(open.remove(open.size() - 1), true));
    }

    public DateTimeFormatterBuilder appendPattern(String pattern) {
        for (int i = 0; i < pattern.length();) {
            char c = pattern.charAt(i);
            int end = i + 1;
            if (c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z') {
                while (end < pattern.length() && pattern.charAt(end) == c) end++;
                if (c == 'p') padNext(end - i);
                else letters(c, end - i);
            } else if (c == '\'') {
                StringBuilder text = new StringBuilder();
                for (; end < pattern.length(); end++) {
                    if (pattern.charAt(end) != '\'') text.append(pattern.charAt(end));
                    else if (end + 1 < pattern.length() && pattern.charAt(end + 1) == '\'') text.append(pattern.charAt(end++));
                    else break;
                }
                if (end >= pattern.length()) throw new IllegalArgumentException("Pattern ends with an incomplete string literal: " + pattern);
                appendLiteral(text.length() == 0 ? "'" : text.toString());
                end++;
            } else if (c == '[') optionalStart();
            else if (c == ']') {
                if (open.size() == 1) throw new IllegalArgumentException("Pattern invalid as it contains ] without previous [");
                optionalEnd();
            } else if (c == '{' || c == '}' || c == '#') throw new IllegalArgumentException("Pattern includes reserved character: '" + c + "'");
            else appendLiteral(c);
            i = end;
        }
        return this;
    }

    private void letters(char c, int n) {
        switch (c) {
            case 'u': year(ChronoField.YEAR, n); break;
            case 'y': year(ChronoField.YEAR_OF_ERA, n); break;
            case 'Y': year(ChronoField.YEAR, n); break;
            case 'M':
            case 'L': words(ChronoField.MONTH_OF_YEAR, n); break;
            case 'E': words(ChronoField.DAY_OF_WEEK, Math.max(n, 3)); break;
            case 'e':
            case 'c':
                if (n > 2) words(ChronoField.DAY_OF_WEEK, n);
                else number(WeekFields.SUNDAY_START.dayOfWeek(), n);
                break;
            case 'G': appendText(ChronoField.ERA, n == 4 ? TextStyle.FULL : TextStyle.SHORT); break;
            case 'a': appendText(ChronoField.AMPM_OF_DAY, TextStyle.SHORT); break;
            case 'd': number(ChronoField.DAY_OF_MONTH, n); break;
            case 'D': number(ChronoField.DAY_OF_YEAR, n); break;
            case 'w': number(WeekFields.ISO.weekOfWeekBasedYear(), n); break;
            case 'W': number(WeekFields.ISO.weekOfMonth(), n); break;
            case 'H': number(ChronoField.HOUR_OF_DAY, n); break;
            case 'k': number(ChronoField.CLOCK_HOUR_OF_DAY, n); break;
            case 'K': number(ChronoField.HOUR_OF_AMPM, n); break;
            case 'h': number(ChronoField.CLOCK_HOUR_OF_AMPM, n); break;
            case 'm': number(ChronoField.MINUTE_OF_HOUR, n); break;
            case 's': number(ChronoField.SECOND_OF_MINUTE, n); break;
            case 'S': appendFraction(ChronoField.NANO_OF_SECOND, n, n, false); break;
            case 'n': number(ChronoField.NANO_OF_SECOND, n); break;
            case 'A': number(ChronoField.MILLI_OF_DAY, n); break;
            case 'N': number(ChronoField.NANO_OF_DAY, n); break;
            case 'V': appendZoneId(); break;
            case 'z':
            case 'v': appendZoneText(TextStyle.SHORT); break;
            case 'O': appendLocalizedOffset(n == 4 ? TextStyle.FULL : TextStyle.SHORT); break;
            case 'X':
            case 'x': appendOffset(new String[] {"+HHmm", "+HHMM", "+HH:MM", "+HHMMss", "+HH:MM:ss"}[Math.min(n, 5) - 1], c == 'X' ? "Z" : n == 1 ? "+00" : n % 2 == 0 ? "+0000" : "+00:00"); break;
            case 'Z':
                if (n == 4) appendLocalizedOffset(TextStyle.FULL);
                else if (n == 5) appendOffset("+HH:MM:ss", "Z");
                else appendOffset("+HHMM", "+0000");
                break;
            default: throw new IllegalArgumentException("Unknown pattern letter: " + c);
        }
    }

    private void year(TemporalField field, int n) {
        if (n == 2) appendValueReduced(field, 2, 2, 2000);
        else if (n < 4) appendValue(field, n, 19, SignStyle.NORMAL);
        else appendValue(field, n, 19, SignStyle.EXCEEDS_PAD);
    }

    private void number(TemporalField field, int n) {
        if (n == 1) appendValue(field);
        else appendValue(field, n);
    }

    private void words(TemporalField field, int n) {
        if (n < 3) number(field, n);
        else appendText(field, n == 3 ? TextStyle.SHORT : n == 5 ? TextStyle.NARROW : TextStyle.FULL);
    }

    public DateTimeFormatter toFormatter() {
        return toFormatter(Locale.getDefault());
    }

    public DateTimeFormatter toFormatter(Locale locale) {
        while (open.size() > 1) optionalEnd();
        return new DateTimeFormatter(new Piece.Group(new ArrayList<>(open.get(0)), false), locale, null);
    }
}
