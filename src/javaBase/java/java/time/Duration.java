package java.time;

import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;
import java.time.temporal.Temporal;
import java.time.temporal.TemporalAmount;
import java.time.temporal.TemporalUnit;

public final class Duration implements TemporalAmount, Comparable<Duration> {
    public static final Duration ZERO = new Duration(0);
    private final long millis;

    private Duration(long millis) {
        this.millis = millis;
    }

    public static Duration ofMillis(long n) {
        return new Duration(n);
    }

    public static Duration ofSeconds(long n) {
        return new Duration(n * 1000);
    }

    public static Duration ofSeconds(long n, long nanos) {
        return new Duration(n * 1000 + nanos / 1000000);
    }

    public static Duration ofMinutes(long n) {
        return new Duration(n * 60000);
    }

    public static Duration ofHours(long n) {
        return new Duration(n * 3600000);
    }

    public static Duration ofDays(long n) {
        return new Duration(n * 86400000);
    }

    public static Duration ofNanos(long n) {
        return new Duration(n / 1000000);
    }

    public static Duration of(long n, TemporalUnit unit) {
        return new Duration(n * ((ChronoUnit) unit).millis);
    }

    public static Duration between(Temporal from, Temporal to) {
        return new Duration(place(to) - place(from));
    }

    // Where something is in time, or on the clock when it knows no zone.
    static long place(Temporal at) {
        if (at.isSupported(ChronoField.INSTANT_SECONDS)) return Instant.from(at).toEpochMilli();
        if (at instanceof LocalTime) return at.getLong(ChronoField.MILLI_OF_DAY);
        return LocalDateTime.from(at).localMillis();
    }

    public Temporal addTo(Temporal to) {
        return to.plus(millis, ChronoUnit.MILLIS);
    }

    public Temporal subtractFrom(Temporal from) {
        return from.plus(-millis, ChronoUnit.MILLIS);
    }

    public Duration plus(Duration o) {
        return new Duration(millis + o.millis);
    }

    public Duration minus(Duration o) {
        return new Duration(millis - o.millis);
    }

    public Duration plusMillis(long n) {
        return new Duration(millis + n);
    }

    public Duration plusSeconds(long n) {
        return new Duration(millis + n * 1000);
    }

    public Duration multipliedBy(long n) {
        return new Duration(millis * n);
    }

    public Duration dividedBy(long n) {
        return new Duration(millis / n);
    }

    public Duration negated() {
        return new Duration(-millis);
    }

    public Duration abs() {
        return new Duration(Math.abs(millis));
    }

    public boolean isZero() {
        return millis == 0;
    }

    public boolean isNegative() {
        return millis < 0;
    }

    public long toNanos() {
        return millis * 1000000;
    }

    public long toMillis() {
        return millis;
    }

    public long getSeconds() {
        return Math.floorDiv(millis, 1000L);
    }

    public long toSeconds() {
        return getSeconds();
    }

    public int getNano() {
        return (int) Math.floorMod(millis, 1000L) * 1000000;
    }

    public long toMinutes() {
        return millis / 60000;
    }

    public long toHours() {
        return millis / 3600000;
    }

    public long toDays() {
        return millis / 86400000;
    }

    public int compareTo(Duration o) {
        return Long.compare(millis, o.millis);
    }

    public boolean equals(Object o) {
        return o instanceof Duration && ((Duration) o).millis == millis;
    }

    public int hashCode() {
        return Long.hashCode(millis);
    }

    public String toString() {
        if (millis == 0) return "PT0S";
        long hours = millis / 3600000;
        long minutes = millis / 60000 % 60;
        long rest = millis % 60000;
        String seconds = (rest < 0 ? "-" : "") + Math.abs(rest) / 1000;
        String part = String.format("%03d", Math.abs(rest) % 1000);
        while (part.endsWith("0")) part = part.substring(0, part.length() - 1);
        return "PT" + (hours == 0 ? "" : hours + "H") + (minutes == 0 ? "" : minutes + "M") + (rest == 0 ? "" : seconds + (part.isEmpty() ? "" : "." + part) + "S");
    }
}
