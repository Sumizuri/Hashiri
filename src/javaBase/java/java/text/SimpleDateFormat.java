package java.text;

import java.time.DatePattern;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class SimpleDateFormat extends DateFormat {
    private DatePattern pattern;
    private final Locale locale;

    public SimpleDateFormat(String pattern) {
        this(pattern, Locale.getDefault());
    }

    public SimpleDateFormat(String pattern, Locale locale) {
        this.locale = locale;
        applyPattern(pattern);
    }

    public void applyPattern(String text) {
        pattern = new DatePattern(text, locale);
    }

    public String toPattern() {
        return pattern.toString();
    }

    public String format(Date at) {
        return pattern.format(at.getTime(), zone.toZoneId());
    }

    public Date parse(String text, ParsePosition position) {
        DatePattern.Found found = pattern.read(text, position.getIndex());
        if (found.wrongAt >= 0) {
            position.setErrorIndex(found.wrongAt);
            return null;
        }
        position.setIndex(found.end);
        return new Date(found.millis(zone.toZoneId()));
    }
}
