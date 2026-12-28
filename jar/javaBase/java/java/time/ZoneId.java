package java.time;

import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;

public class ZoneId {
    private final String id;

    ZoneId(String id) {
        this.id = id;
    }

    // How far a zone is from Greenwich at a moment, in milliseconds.
    private static native int offset(String id, long at);

    private static native String local();

    public static ZoneId systemDefault() {
        return new ZoneId(local());
    }

    public static ZoneId of(String id) {
        if (id.equals("Z") || id.equals("UTC") || id.equals("GMT")) return ZoneOffset.UTC;
        if (id.startsWith("+") || id.startsWith("-")) return ZoneOffset.of(id);
        offset(id, 0);
        return new ZoneId(id);
    }

    // The zone something is in, or a failure when it knows none.
    public static ZoneId from(TemporalAccessor from) {
        if (from instanceof ZonedDateTime) return ((ZonedDateTime) from).getZone();
        if (from instanceof java.time.format.Parsed) {
            ZoneId zone = ((java.time.format.Parsed) from).zone();
            if (zone != null) return zone;
        }
        if (from.isSupported(ChronoField.OFFSET_SECONDS)) return ZoneOffset.ofTotalSeconds(from.get(ChronoField.OFFSET_SECONDS));
        throw new DateTimeException("Unable to obtain ZoneId from TemporalAccessor: " + from);
    }

    public ZoneId normalized() {
        return this;
    }

    public int offsetAt(long millis) {
        return offset(id, millis);
    }

    // The same for a time as clocks in the zone show it.
    public int offsetOfLocal(long local) {
        int first = offsetAt(local - offsetAt(local));
        return offsetAt(local - first);
    }

    public String getId() {
        return id;
    }

    public String toString() {
        return id;
    }

    public boolean equals(Object o) {
        return o instanceof ZoneId && ((ZoneId) o).id.equals(id);
    }

    public int hashCode() {
        return id.hashCode();
    }
}
