package java.time;

import java.util.ArrayList;
import java.util.Locale;
import java.util.TimeZone;

// Reads and writes dates by a pattern such as "MMM d, yyyy".
public final class DatePattern {
    private final String pattern;
    private final Locale locale;
    // Letters of the same kind in a row, with plain text marked by a quote in front.
    private final ArrayList<String> parts = new ArrayList<>();

    public DatePattern(String pattern, Locale locale) {
        this.pattern = pattern;
        this.locale = locale;
        for (int i = 0; i < pattern.length();) {
            char c = pattern.charAt(i);
            int end = i + 1;
            if (c == '\'') {
                StringBuilder text = new StringBuilder("'");
                for (; end < pattern.length(); end++) {
                    if (pattern.charAt(end) != '\'') text.append(pattern.charAt(end));
                    else if (end + 1 < pattern.length() && pattern.charAt(end + 1) == '\'') text.append(pattern.charAt(end++));
                    else break;
                }
                parts.add(text.length() == 1 ? "''" : text.toString());
                i = end + 1;
                continue;
            }
            boolean letter = c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z';
            if (letter && "GyuYMLdDEeaHkKhmsSzZXx".indexOf(c) < 0) throw new IllegalArgumentException("Illegal pattern character '" + c + "'");
            while (letter && end < pattern.length() && pattern.charAt(end) == c) end++;
            if (letter || c != '[' && c != ']') parts.add(letter ? pattern.substring(i, end) : "'" + c);
            i = end;
        }
    }

    // Twelve months or seven days starting with Monday, long or short, as the language writes them.
    private static native String[] names(String locale, String kind);

    // One name, with the first month and Monday as number zero.
    public static String nameOf(String kind, int at, java.time.format.TextStyle style, Locale locale) {
        java.time.format.TextStyle full = java.time.format.TextStyle.FULL;
        boolean whole = style == full || style == java.time.format.TextStyle.FULL_STANDALONE;
        String name = known(locale.toLanguageTag(), kind + (whole ? "Long" : "Short"))[at];
        return style.ordinal() >= java.time.format.TextStyle.NARROW.ordinal() ? name.substring(0, 1).toUpperCase() : name;
    }

    private static final java.util.HashMap<String, String[]> asked = new java.util.HashMap<>();

    private static String[] known(String locale, String kind) {
        String key = locale + kind;
        String[] found = asked.get(key);
        if (found == null) asked.put(key, found = names(locale, kind));
        return found;
    }

    private String[] names(char kind, int length) {
        return known(locale.toLanguageTag(), (kind == 'E' ? "day" : "month") + (length > 3 ? "Long" : "Short"));
    }

    private static String padded(long value, int length) {
        String text = Long.toString(value);
        return text.length() >= length ? text : "0".repeat(length - text.length()) + text;
    }

    public String format(long at, ZoneId zone) {
        LocalDateTime t = LocalDateTime.ofInstant(Instant.ofEpochMilli(at), zone);
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            int n = part.length();
            switch (part.charAt(0)) {
                case '\'': out.append(part, 1, n); break;
                case 'G': out.append("AD"); break;
                case 'y':
                case 'u':
                case 'Y': out.append(n == 2 ? padded(t.getYear() % 100, 2) : padded(t.getYear(), n)); break;
                case 'M':
                case 'L': out.append(n > 2 ? names('M', n)[t.getMonthValue() - 1] : padded(t.getMonthValue(), n)); break;
                case 'd': out.append(padded(t.getDayOfMonth(), n)); break;
                case 'D': out.append(padded(t.toLocalDate().toEpochDay() - LocalDate.of(t.getYear(), 1, 1).toEpochDay() + 1, n)); break;
                case 'E':
                case 'e': out.append(names('E', n)[(int) Math.floorMod(t.toLocalDate().toEpochDay() + 3, 7L)]); break;
                case 'a': out.append(t.getHour() < 12 ? "AM" : "PM"); break;
                case 'H': out.append(padded(t.getHour(), n)); break;
                case 'k': out.append(padded(t.getHour() == 0 ? 24 : t.getHour(), n)); break;
                case 'K': out.append(padded(t.getHour() % 12, n)); break;
                case 'h': out.append(padded((t.getHour() + 11) % 12 + 1, n)); break;
                case 'm': out.append(padded(t.getMinute(), n)); break;
                case 's': out.append(padded(t.getSecond(), n)); break;
                case 'S': out.append(padded(Math.floorMod(at, 1000L), 3)); break;
                default: out.append(offset(part, zone.offsetAt(at) / 60000)); break;
            }
        }
        return out.toString();
    }

    private static String offset(String part, int minutes) {
        char kind = part.charAt(0);
        if (minutes == 0 && kind == 'X') return "Z";
        if (minutes == 0 && kind == 'z') return "GMT";
        String sign = minutes < 0 ? "-" : "+";
        int size = Math.abs(minutes);
        boolean colon = kind == 'z' || (kind == 'X' || kind == 'x') && part.length() == 3;
        String hours = (kind == 'z' ? "GMT" : "") + sign + padded(size / 60, 2);
        return (kind == 'X' || kind == 'x') && part.length() == 1 ? hours : hours + (colon ? ":" : "") + padded(size % 60, 2);
    }

    // What was read out of a text.
    public static final class Found {
        public int end;
        public int wrongAt = -1;
        int year = 1970;
        int month = 1;
        int day = 1;
        int hour;
        int half = -1;
        int minute;
        int second;
        int milli;
        ZoneId zone;

        public LocalDateTime local() {
            int h = half < 0 ? hour : hour % 12 + half * 12;
            return LocalDateTime.of(year, 1, 1, 0, 0).plusMonths(month - 1).plusDays(day - 1).plusSeconds(h * 3600L + minute * 60L + second).plusMillis(milli);
        }

        public ZoneId zone() {
            return zone;
        }

        public long millis(ZoneId usual) {
            return local().atZone(zone == null ? usual : zone).toInstant().toEpochMilli();
        }
    }

    public Found read(String text, int from) {
        Found out = new Found();
        int at = from;
        for (int i = 0; i < parts.size(); i++) {
            String part = parts.get(i);
            char kind = part.charAt(0);
            int n = part.length();
            if (kind == '\'') {
                String wanted = part.substring(1);
                if (wanted.equals(" ")) {
                    int start = at;
                    while (at < text.length() && Character.isWhitespace(text.charAt(at))) at++;
                    if (at == start) return wrong(out, at);
                } else if (text.startsWith(wanted, at)) at += wanted.length();
                else return wrong(out, at);
                continue;
            }
            while (at < text.length() && text.charAt(at) == ' ') at++;
            int next = "zZXx".indexOf(kind) >= 0 ? zone(text, at, out)
                : (kind == 'M' || kind == 'L') && n > 2 || kind == 'E' || kind == 'a' ? word(text, at, kind, n, out)
                : number(text, at, kind, n, i + 1 < parts.size() && "GyuYMLdDHkKhmsS".indexOf(parts.get(i + 1).charAt(0)) >= 0, out);
            if (next < 0) return wrong(out, at);
            at = next;
        }
        out.end = at;
        return out;
    }

    private static Found wrong(Found out, int at) {
        out.wrongAt = at;
        return out;
    }

    private static int number(String text, int at, char kind, int length, boolean tight, Found out) {
        int end = at;
        while (end < text.length() && Character.isDigit(text.charAt(end)) && end - at < (tight ? length : 9)) end++;
        if (end == at) return -1;
        int value = Integer.parseInt(text.substring(at, end));
        switch (kind) {
            case 'y':
            case 'u':
            case 'Y':
                if (length <= 2 && end - at == 2) {
                    int now = LocalDate.now().getYear();
                    value += now / 100 * 100;
                    if (value > now + 20) value -= 100;
                }
                out.year = value;
                break;
            case 'M':
            case 'L': out.month = value; break;
            case 'd': out.day = value; break;
            case 'D': out.day = value; break;
            case 'H': out.hour = value; break;
            case 'k': out.hour = value % 24; break;
            case 'K':
            case 'h': out.hour = value; if (out.half < 0) out.half = 0; break;
            case 'm': out.minute = value; break;
            case 's': out.second = value; break;
            case 'S': out.milli = Integer.parseInt((text.substring(at, end) + "00").substring(0, 3)); break;
            default: break;
        }
        return end;
    }

    private int word(String text, int at, char kind, int length, Found out) {
        if (kind == 'a') {
            if (text.regionMatches(true, at, "am", 0, 2)) out.half = 0;
            else if (text.regionMatches(true, at, "pm", 0, 2)) out.half = 1;
            else return -1;
            return at + 2;
        }
        int best = -1;
        int size = 0;
        for (int size3 = 4; size3 >= 3; size3--) {
            String[] names = names(kind == 'E' ? 'E' : 'M', size3);
            for (int i = 0; i < names.length; i++) {
                String name = names[i];
                if (name.length() > size && text.regionMatches(true, at, name, 0, name.length())) {
                    best = i;
                    size = name.length();
                }
            }
        }
        if (best < 0) return -1;
        if (kind != 'E') out.month = best + 1;
        return at + size;
    }

    private static int zone(String text, int at, Found out) {
        if (at >= text.length()) return -1;
        char c = text.charAt(at);
        if (c == 'Z') {
            out.zone = ZoneOffset.UTC;
            return at + 1;
        }
        int start = text.startsWith("GMT", at) || text.startsWith("UTC", at) ? at + 3 : at;
        c = start < text.length() ? text.charAt(start) : ' ';
        if (c == '+' || c == '-') {
            int end = start + 1;
            while (end < text.length() && end - start < 6 && (Character.isDigit(text.charAt(end)) || text.charAt(end) == ':')) end++;
            out.zone = ZoneOffset.of(text.substring(start, end));
            return end;
        }
        if (start > at) {
            out.zone = ZoneOffset.UTC;
            return start;
        }
        int end = at;
        while (end < text.length() && (Character.isLetter(text.charAt(end)) || text.charAt(end) == '/' || text.charAt(end) == '_')) end++;
        if (end == at) return -1;
        out.zone = TimeZone.getTimeZone(text.substring(at, end)).toZoneId();
        return end;
    }

    public String toString() {
        return pattern;
    }
}
