package java.time;

import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;
import java.time.temporal.Temporal;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalField;
import java.time.temporal.TemporalUnit;

public final class LocalTime implements Temporal, Comparable<LocalTime> {
    public static final LocalTime MIN = new LocalTime(0);
    public static final LocalTime MIDNIGHT = MIN;
    public static final LocalTime NOON = new LocalTime(43200000);
    public static final LocalTime MAX = new LocalTime(86399999);
    private final long millis;

    private LocalTime(long millis) {
        this.millis = Math.floorMod(millis, 86400000L);
    }

    static LocalTime ofMillis(long millis) {
        return new LocalTime(millis);
    }

    long millis() {
        return millis;
    }

    public static LocalTime of(int hour, int minute) {
        return of(hour, minute, 0);
    }

    public static LocalTime of(int hour, int minute, int second) {
        return of(hour, minute, second, 0);
    }

    public static LocalTime of(int hour, int minute, int second, int nano) {
        if (hour < 0 || hour > 23 || minute < 0 || minute > 59 || second < 0 || second > 59) throw new DateTimeException("Invalid time " + hour + ":" + minute + ":" + second);
        return new LocalTime(((hour * 60L + minute) * 60 + second) * 1000 + nano / 1000000);
    }

    public static LocalTime ofSecondOfDay(long second) {
        return new LocalTime(second * 1000);
    }

    public static LocalTime now() {
        return LocalDateTime.now().toLocalTime();
    }

    public static LocalTime now(ZoneId zone) {
        return LocalDateTime.now(zone).toLocalTime();
    }

    public static LocalTime from(TemporalAccessor from) {
        return new LocalTime(from.getLong(ChronoField.MILLI_OF_DAY));
    }

    public static LocalTime parse(CharSequence text) {
        return LocalDateTime.parse("1970-01-01T" + text).toLocalTime();
    }

    public static LocalTime parse(CharSequence text, java.time.format.DateTimeFormatter format) {
        return format.parse(text, LocalTime::from);
    }

    public String format(java.time.format.DateTimeFormatter format) {
        return format.format(this);
    }

    public LocalDateTime atDate(LocalDate day) {
        return day.atTime(this);
    }

    public int getHour() {
        return (int) (millis / 3600000);
    }

    public int getMinute() {
        return (int) (millis / 60000 % 60);
    }

    public int getSecond() {
        return (int) (millis / 1000 % 60);
    }

    public int getNano() {
        return (int) (millis % 1000) * 1000000;
    }

    public int toSecondOfDay() {
        return (int) (millis / 1000);
    }

    public LocalTime plus(long amount, TemporalUnit unit) {
        return new LocalTime(millis + amount * ((ChronoUnit) unit).millis);
    }

    public LocalTime minus(long amount, TemporalUnit unit) {
        return plus(-amount, unit);
    }

    public LocalTime plusHours(long n) {
        return plus(n, ChronoUnit.HOURS);
    }

    public LocalTime plusMinutes(long n) {
        return plus(n, ChronoUnit.MINUTES);
    }

    public LocalTime plusSeconds(long n) {
        return plus(n, ChronoUnit.SECONDS);
    }

    public LocalTime minusHours(long n) {
        return plusHours(-n);
    }

    public LocalTime minusMinutes(long n) {
        return plusMinutes(-n);
    }

    public LocalTime minusSeconds(long n) {
        return plusSeconds(-n);
    }

    public long getLong(TemporalField field) {
        if (!(field instanceof ChronoField)) return field.getFrom(this);
        if (!((ChronoField) field).isTimeBased()) throw ChronoField.missing(field);
        return ((ChronoField) field).of(millis);
    }

    public boolean isAfter(LocalTime o) {
        return millis > o.millis;
    }

    public boolean isBefore(LocalTime o) {
        return millis < o.millis;
    }

    public int compareTo(LocalTime o) {
        return Long.compare(millis, o.millis);
    }

    public boolean equals(Object o) {
        return o instanceof LocalTime && ((LocalTime) o).millis == millis;
    }

    public int hashCode() {
        return Long.hashCode(millis);
    }

    public String toString() {
        int nano = getNano();
        String text = String.format("%02d:%02d", getHour(), getMinute());
        if (getSecond() == 0 && nano == 0) return text;
        return text + String.format(":%02d", getSecond()) + (nano == 0 ? "" : String.format(".%03d", nano / 1000000));
    }

    public LocalTime plus(java.time.temporal.TemporalAmount amount) {
        return (LocalTime) amount.addTo(this);
    }

    public LocalTime minus(java.time.temporal.TemporalAmount amount) {
        return (LocalTime) amount.subtractFrom(this);
    }
}
