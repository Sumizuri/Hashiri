package java.time.format;

import java.time.DateTimeException;
import java.time.DatePattern;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalField;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

// One part of a date format, which writes itself and finds itself in a text again.
abstract class Piece {
    abstract void write(TemporalAccessor from, Locale locale, StringBuilder out);

    // Where the text goes on after this part, or a number below zero when it isn't there.
    abstract int read(Reading in, int at);

    // The digits this part always takes, or zero when that is open.
    int fixed() {
        return 0;
    }

    static final class Reading {
        final String text;
        final Locale locale;
        Parsed out = new Parsed();
        boolean anyCase;
        boolean loose;
        int wrongAt;

        Reading(String text, Locale locale) {
            this.text = text;
            this.locale = locale;
        }

        boolean starts(String what, int at) {
            return text.regionMatches(anyCase, at, what, 0, what.length());
        }

        int wrong(int at) {
            if (at > wrongAt) wrongAt = at;
            return -1;
        }
    }

    static final class Plain extends Piece {
        private final String text;

        Plain(String text) {
            this.text = text;
        }

        void write(TemporalAccessor from, Locale locale, StringBuilder out) {
            out.append(text);
        }

        int read(Reading in, int at) {
            return in.starts(text, at) ? at + text.length() : in.wrong(at);
        }
    }

    // Changes how the parts after it are read.
    static final class Mode extends Piece {
        private final char kind;

        Mode(char kind) {
            this.kind = kind;
        }

        void write(TemporalAccessor from, Locale locale, StringBuilder out) {
        }

        int read(Reading in, int at) {
            if (kind == 'i') in.anyCase = true;
            else if (kind == 's') in.anyCase = false;
            else in.loose = kind == 'l';
            return at;
        }
    }

    static final class Usual extends Piece {
        private final TemporalField field;
        private final long value;

        Usual(TemporalField field, long value) {
            this.field = field;
            this.value = value;
        }

        void write(TemporalAccessor from, Locale locale, StringBuilder out) {
        }

        int read(Reading in, int at) {
            if (field instanceof ChronoField && !in.out.has((ChronoField) field)) in.out.set(field, value);
            return at;
        }
    }

    static final class Group extends Piece {
        final List<Piece> parts;
        final boolean optional;

        Group(List<Piece> parts, boolean optional) {
            this.parts = parts;
            this.optional = optional;
        }

        void write(TemporalAccessor from, Locale locale, StringBuilder out) {
            int start = out.length();
            try {
                for (Piece part : parts) part.write(from, locale, out);
            } catch (DateTimeException missing) {
                if (!optional) throw missing;
                out.setLength(start);
            }
        }

        int read(Reading in, int at) {
            Object[] kept = optional ? in.out.keep() : null;
            int next = at;
            for (int i = 0; i < parts.size() && next >= 0; i++) {
                Piece part = parts.get(i);
                if (part instanceof Digits) {
                    int after = 0;
                    if (part.fixed() == 0) for (int k = i + 1; k < parts.size() && parts.get(k).fixed() > 0; k++) after += parts.get(k).fixed();
                    next = ((Digits) part).read(in, next, after);
                } else next = part.read(in, next);
            }
            if (next >= 0 || !optional) return next;
            in.out.restore(kept);
            return at;
        }
    }

    static final class Padded extends Piece {
        private final Piece part;
        private final int width;
        private final char with;

        Padded(Piece part, int width, char with) {
            this.part = part;
            this.width = width;
            this.with = with;
        }

        void write(TemporalAccessor from, Locale locale, StringBuilder out) {
            int start = out.length();
            part.write(from, locale, out);
            while (out.length() - start < width) out.insert(start, with);
        }

        int read(Reading in, int at) {
            while (at < in.text.length() && in.text.charAt(at) == with) at++;
            return part.read(in, at);
        }
    }

    static final class Digits extends Piece {
        private final TemporalField field;
        private final int least;
        private final int most;
        private final SignStyle sign;
        // The first year two digits can stand for, or none.
        private final int base;

        Digits(TemporalField field, int least, int most, SignStyle sign, int base) {
            this.field = field;
            this.least = least;
            this.most = most;
            this.sign = sign;
            this.base = base;
        }

        int fixed() {
            return least == most && sign == SignStyle.NOT_NEGATIVE ? least : 0;
        }

        void write(TemporalAccessor from, Locale locale, StringBuilder out) {
            long value = from.getLong(field);
            if (base != 0) value = Math.floorMod(value, power(least));
            String text = Long.toString(Math.abs(value));
            if (text.length() > most) throw new DateTimeException("Field " + field + " cannot be printed as the value " + value + " exceeds the maximum print width of " + most);
            if (value < 0 && sign != SignStyle.NEVER) out.append('-');
            else if (value >= 0 && (sign == SignStyle.ALWAYS || sign == SignStyle.EXCEEDS_PAD && text.length() > least && least < 19)) out.append('+');
            for (int i = text.length(); i < least; i++) out.append('0');
            out.append(text);
        }

        private static long power(int n) {
            long out = 1;
            for (int i = 0; i < n; i++) out *= 10;
            return out;
        }

        int read(Reading in, int at) {
            return read(in, at, 0);
        }

        int read(Reading in, int at, int after) {
            int start = at;
            boolean minus = false;
            boolean plus = false;
            if (at < in.text.length() && fixed() == 0) {
                minus = in.text.charAt(at) == '-';
                plus = in.text.charAt(at) == '+';
                if (minus && sign == SignStyle.NOT_NEGATIVE || plus && sign != SignStyle.ALWAYS && sign != SignStyle.EXCEEDS_PAD) return in.wrong(at);
                if (minus || plus) at++;
            }
            int end = at;
            while (end < in.text.length() && end - at < (in.loose ? 19 : most) + after && end - at < 18 && in.text.charAt(end) >= '0' && in.text.charAt(end) <= '9') end++;
            end = Math.max(at, Math.max(end - after, Math.min(end, at + least)));
            int size = end - at;
            if (size == 0 || !in.loose && size < least) return in.wrong(start);
            if (!in.loose && sign == SignStyle.EXCEEDS_PAD && (size > least) != plus) return in.wrong(start);
            long value = Long.parseLong(in.text.substring(at, end));
            if (base != 0 && size == least) {
                long full = power(least);
                value += base - Math.floorMod((long) base, full);
                if (value < base) value += full;
            }
            return in.out.set(field, minus ? -value : value) ? end : in.wrong(start);
        }
    }

    static final class Fraction extends Piece {
        private final int least;
        private final int most;
        private final boolean point;

        Fraction(int least, int most, boolean point) {
            this.least = least;
            this.most = most;
            this.point = point;
        }

        void write(TemporalAccessor from, Locale locale, StringBuilder out) {
            String text = Long.toString(1000000000L + from.getLong(ChronoField.NANO_OF_SECOND)).substring(1);
            int end = Math.min(most, 9);
            while (end > least && text.charAt(end - 1) == '0') end--;
            if (end > 0) out.append(point ? "." : "").append(text, 0, end);
        }

        int read(Reading in, int at) {
            int start = at;
            if (point) {
                if (at >= in.text.length() || in.text.charAt(at) != '.') return least > 0 ? in.wrong(at) : at;
                at++;
            }
            int end = at;
            while (end < in.text.length() && end - at < (in.loose ? 9 : most) && in.text.charAt(end) >= '0' && in.text.charAt(end) <= '9') end++;
            if (end == at && (point || least > 0) || !in.loose && end - at < least) return in.wrong(start);
            if (end == at) return at;
            return in.out.set(ChronoField.NANO_OF_SECOND, Long.parseLong((in.text.substring(at, end) + "00000000").substring(0, 9))) ? end : in.wrong(start);
        }
    }

    static final class Words extends Piece {
        private final TemporalField field;
        private final TextStyle style;
        private final Map<Long, String> names;

        Words(TemporalField field, TextStyle style, Map<Long, String> names) {
            this.field = field;
            this.style = style;
            this.names = names;
        }

        private String name(long value, TextStyle style, Locale locale) {
            if (names != null) return names.get(value);
            if (field == ChronoField.MONTH_OF_YEAR) return DatePattern.nameOf("month", (int) value - 1, style, locale);
            if (field == ChronoField.DAY_OF_WEEK) return DatePattern.nameOf("day", (int) value - 1, style, locale);
            if (field == ChronoField.AMPM_OF_DAY) return value == 0 ? "AM" : "PM";
            if (field == ChronoField.ERA) return style == TextStyle.FULL ? value == 0 ? "Before Christ" : "Anno Domini" : value == 0 ? "BC" : "AD";
            return null;
        }

        void write(TemporalAccessor from, Locale locale, StringBuilder out) {
            long value = from.getLong(field);
            String name = name(value, style, locale);
            out.append(name == null ? Long.toString(value) : name);
        }

        int read(Reading in, int at) {
            long found = -1;
            int size = 0;
            int first = field == ChronoField.AMPM_OF_DAY || field == ChronoField.ERA ? 0 : 1;
            int last = field == ChronoField.MONTH_OF_YEAR ? 12 : field == ChronoField.DAY_OF_WEEK ? 7 : first == 0 ? 1 : 0;
            if (names != null) {
                for (Map.Entry<Long, String> each : names.entrySet()) {
                    if (each.getValue().length() <= size || !in.starts(each.getValue(), at)) continue;
                    size = each.getValue().length();
                    found = each.getKey();
                }
            } else for (long value = first; value <= last; value++) {
                for (TextStyle each : in.loose ? new TextStyle[] {TextStyle.FULL, TextStyle.SHORT} : new TextStyle[] {style}) {
                    String name = name(value, each, in.locale);
                    if (name.length() <= size || !in.starts(name, at)) continue;
                    size = name.length();
                    found = value;
                }
            }
            if (size == 0) return names == null && last > 1 && !in.loose ? in.wrong(at) : new Digits(field, 1, 19, SignStyle.NORMAL, 0).read(in, at);
            return in.out.set(field, found) ? at + size : in.wrong(at);
        }
    }

    // How far from Greenwich, written by one of the usual shapes such as "+HH:MM".
    static final class Offset extends Piece {
        private final String shape;
        private final String zero;

        Offset(String shape, String zero) {
            this.shape = shape;
            this.zero = zero;
        }

        private static String two(int n) {
            return n < 10 ? "0" + n : "" + n;
        }

        void write(TemporalAccessor from, Locale locale, StringBuilder out) {
            int all = from.get(ChronoField.OFFSET_SECONDS);
            if (all == 0) {
                out.append(zero);
                return;
            }
            int size = Math.abs(all);
            String colon = shape.indexOf(':') >= 0 ? ":" : "";
            out.append(all < 0 ? '-' : '+').append(two(size / 3600));
            if (shape.indexOf('M') >= 0 || shape.indexOf('m') >= 0 && size / 60 % 60 > 0) out.append(colon).append(two(size / 60 % 60));
            if (shape.indexOf('S') >= 0 || shape.indexOf('s') >= 0 && size % 60 > 0) out.append(colon).append(two(size % 60));
        }

        int read(Reading in, int at) {
            if (at < in.text.length() && (in.text.charAt(at) == '+' || in.text.charAt(at) == '-')) {
                boolean colon = shape.indexOf(':') >= 0;
                int end = at + 1;
                int[] parts = new int[3];
                int n = 0;
                for (; n < 3; n++) {
                    int from = n > 0 && end < in.text.length() && in.text.charAt(end) == ':' && (colon || in.loose) ? end + 1 : end;
                    if (n > 0 && colon && from == end && !in.loose) break;
                    if (from + 2 > in.text.length() || !Character.isDigit(in.text.charAt(from)) || !Character.isDigit(in.text.charAt(from + 1))) break;
                    parts[n] = Integer.parseInt(in.text.substring(from, from + 2));
                    end = from + 2;
                    if (n == 0 && shape.toLowerCase().indexOf('m') < 0 || n == 1 && shape.toLowerCase().indexOf('s') < 0) {
                        n++;
                        break;
                    }
                }
                if (n == 0 || n == 1 && shape.indexOf('M') >= 0 && !in.loose || parts[0] > 18 || parts[1] > 59) return in.wrong(at);
                int all = (parts[0] * 60 + parts[1]) * 60 + parts[2];
                return in.out.set(ChronoField.OFFSET_SECONDS, in.text.charAt(at) == '-' ? -all : all) ? end : in.wrong(at);
            }
            if (!in.starts(zero, at)) return in.wrong(at);
            return in.out.set(ChronoField.OFFSET_SECONDS, 0) ? at + zero.length() : in.wrong(at);
        }
    }

    // A named zone. A plain distance from Greenwich is not one.
    static final class Region extends Zone {
        Region() {
            super(false);
        }

        void write(TemporalAccessor from, Locale locale, StringBuilder out) {
            if (ZoneId.from(from) instanceof ZoneOffset) throw new DateTimeException("Unable to extract ZoneId from temporal " + from);
            super.write(from, locale, out);
        }
    }

    static class Zone extends Piece {
        private final boolean named;

        Zone(boolean named) {
            this.named = named;
        }

        void write(TemporalAccessor from, Locale locale, StringBuilder out) {
            ZoneId zone = ZoneId.from(from);
            if (!named || zone instanceof ZoneOffset) out.append(zone.getId());
            else {
                long at = from.isSupported(ChronoField.INSTANT_SECONDS) ? Instant.from(from).toEpochMilli() : System.currentTimeMillis();
                out.append(new DatePattern("z", locale).format(at, zone));
            }
        }

        int read(Reading in, int at) {
            if (at < in.text.length() && in.text.charAt(at) == 'Z' && (at + 1 == in.text.length() || !Character.isLetter(in.text.charAt(at + 1)))) {
                in.out.zone = ZoneOffset.UTC;
                return at + 1;
            }
            int start = in.starts("GMT", at) || in.starts("UTC", at) ? at + 3 : at;
            if (start < in.text.length() && (in.text.charAt(start) == '+' || in.text.charAt(start) == '-')) {
                int end = start + 1;
                while (end < in.text.length() && end - start < 9 && (Character.isDigit(in.text.charAt(end)) || in.text.charAt(end) == ':')) end++;
                if (end == start + 1) return in.wrong(start);
                in.out.zone = ZoneOffset.of(in.text.substring(start, end));
                return end;
            }
            if (start > at && (start == in.text.length() || !Character.isLetter(in.text.charAt(start)))) {
                in.out.zone = ZoneOffset.UTC;
                return start;
            }
            int end = at;
            while (end < in.text.length() && (Character.isLetterOrDigit(in.text.charAt(end)) || "/_-+".indexOf(in.text.charAt(end)) >= 0)) end++;
            if (end == at) return in.wrong(at);
            String name = in.text.substring(at, end);
            try {
                in.out.zone = name.indexOf('/') > 0 ? ZoneId.of(name) : TimeZone.getTimeZone(name).toZoneId();
            } catch (DateTimeException unknown) {
                return in.wrong(at);
            }
            return end;
        }
    }

    static final class Moment extends Piece {
        void write(TemporalAccessor from, Locale locale, StringBuilder out) {
            out.append(Instant.from(from));
        }

        int read(Reading in, int at) {
            int next = ((Group) DateTimeFormatter.ISO_OFFSET_DATE_TIME.parts).read(in, at);
            return next;
        }
    }
}
