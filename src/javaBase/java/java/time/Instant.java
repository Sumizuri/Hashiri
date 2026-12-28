package java.time;

import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;
import java.time.temporal.Temporal;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalAmount;
import java.time.temporal.TemporalField;
import java.time.temporal.TemporalUnit;

public final class Instant implements Temporal, Comparable<Instant> {
    public static final Instant EPOCH = new Instant(0);
    public static final Instant MIN = new Instant(-9223372036854775L * 1000);
    public static final Instant MAX = new Instant(9223372036854775L * 1000);
    private final long millis;

    private Instant(long millis) {
        this.millis = millis;
    }

    public static Instant now() {
        return new Instant(System.currentTimeMillis());
    }

    public static Instant ofEpochMilli(long millis) {
        return new Instant(millis);
    }

    public static Instant ofEpochSecond(long seconds) {
        return new Instant(seconds * 1000);
    }

    public static Instant parse(CharSequence text) {
        return OffsetDateTime.parse(text).toInstant();
    }

    public long toEpochMilli() {
        return millis;
    }

    public long getEpochSecond() {
        return Math.floorDiv(millis, 1000L);
    }

    public ZonedDateTime atZone(ZoneId zone) {
        return ZonedDateTime.ofInstant(this, zone);
    }

    public int compareTo(Instant o) {
        return Long.compare(millis, o.millis);
    }

    public boolean equals(Object o) {
        return o instanceof Instant && ((Instant) o).millis == millis;
    }

    public int hashCode() {
        return Long.hashCode(millis);
    }

    public String toString() {
        return LocalDateTime.ofMillis(millis) + (millis % 60000 == 0 ? ":00Z" : "Z");
    }

    public static Instant ofEpochSecond(long seconds, long nanos) {
        return new Instant(seconds * 1000 + Math.floorDiv(nanos, 1000000L));
    }

    public static Instant from(TemporalAccessor from) {
        if (from instanceof Instant) return (Instant) from;
        return new Instant(from.getLong(ChronoField.INSTANT_SECONDS) * 1000 + from.getLong(ChronoField.MILLI_OF_SECOND));
    }

    public int getNano() {
        return (int) Math.floorMod(millis, 1000L) * 1000000;
    }

    public OffsetDateTime atOffset(ZoneOffset offset) {
        return OffsetDateTime.ofInstant(this, offset);
    }

    public Instant plus(long amount, TemporalUnit unit) {
        return new Instant(millis + amount * ((ChronoUnit) unit).millis);
    }

    public Instant minus(long amount, TemporalUnit unit) {
        return plus(-amount, unit);
    }

    public Instant plus(TemporalAmount amount) {
        return (Instant) amount.addTo(this);
    }

    public Instant minus(TemporalAmount amount) {
        return (Instant) amount.subtractFrom(this);
    }

    public Instant plusMillis(long n) {
        return new Instant(millis + n);
    }

    public Instant plusSeconds(long n) {
        return new Instant(millis + n * 1000);
    }

    public Instant minusMillis(long n) {
        return new Instant(millis - n);
    }

    public Instant minusSeconds(long n) {
        return new Instant(millis - n * 1000);
    }

    public Instant truncatedTo(TemporalUnit unit) {
        return new Instant(((ChronoUnit) unit).cut(millis));
    }

    public boolean isAfter(Instant o) {
        return millis > o.millis;
    }

    public boolean isBefore(Instant o) {
        return millis < o.millis;
    }

    public long getLong(TemporalField field) {
        if (field == ChronoField.INSTANT_SECONDS) return getEpochSecond();
        if (field == ChronoField.NANO_OF_SECOND || field == ChronoField.MICRO_OF_SECOND || field == ChronoField.MILLI_OF_SECOND) return ((ChronoField) field).of(millis);
        throw ChronoField.missing(field);
    }
}
