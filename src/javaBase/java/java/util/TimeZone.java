package java.util;

import java.time.ZoneId;
import java.time.ZoneOffset;

public class TimeZone {
    private static TimeZone usual;
    private final ZoneId zone;
    private final String id;

    private TimeZone(ZoneId zone, String id) {
        this.zone = zone;
        this.id = id;
    }

    public static TimeZone getTimeZone(String id) {
        try {
            if (id.startsWith("GMT") && id.length() > 3) return new TimeZone(ZoneOffset.of(id.substring(3)), id);
            return new TimeZone(ZoneId.of(id), id);
        } catch (RuntimeException e) {
            return new TimeZone(ZoneOffset.UTC, "GMT");
        }
    }

    public static TimeZone getTimeZone(ZoneId zone) {
        return new TimeZone(zone, zone.getId());
    }

    public static TimeZone getDefault() {
        if (usual == null) usual = getTimeZone(ZoneId.systemDefault());
        return usual;
    }

    public static void setDefault(TimeZone zone) {
        usual = zone;
    }

    public String getID() {
        return id;
    }

    public ZoneId toZoneId() {
        return zone;
    }

    public int getOffset(long at) {
        return zone.offsetAt(at);
    }

    public int getRawOffset() {
        return zone.offsetAt(0);
    }

    public boolean equals(Object o) {
        return o instanceof TimeZone && ((TimeZone) o).id.equals(id);
    }

    public int hashCode() {
        return id.hashCode();
    }
}
