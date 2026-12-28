package java.time;

import java.time.chrono.ChronoZonedDateTime;
import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalField;
import java.time.temporal.TemporalUnit;

public final class ZonedDateTime implements ChronoZonedDateTime<LocalDate> {
    private final long millis;
    private final ZoneId zone;

    private ZonedDateTime(long millis, ZoneId zone) {
        this.millis = millis;
        this.zone = zone;
    }

    public static ZonedDateTime now() {
        return now(ZoneId.systemDefault());
    }

    public static ZonedDateTime now(ZoneId zone) {
        return new ZonedDateTime(System.currentTimeMillis(), zone);
    }

    public static ZonedDateTime ofInstant(Instant at, ZoneId zone) {
        return new ZonedDateTime(at.toEpochMilli(), zone);
    }

    static ZonedDateTime ofLocal(LocalDateTime at, ZoneId zone) {
        return new ZonedDateTime(at.localMillis() - zone.offsetOfLocal(at.localMillis()), zone);
    }

    public static ZonedDateTime parse(CharSequence text) {
        OffsetDateTime at = OffsetDateTime.parse(text);
        return new ZonedDateTime(at.toInstant().toEpochMilli(), at.getOffset());
    }

    public ZonedDateTime plus(long amount, TemporalUnit unit) {
        ChronoUnit u = (ChronoUnit) unit;
        // Hours and less pass the same everywhere, while days follow the clocks of the zone.
        if (u.months == 0 && u.millis < 86400000L) return new ZonedDateTime(millis + amount * u.millis, zone);
        return ofLocal(toLocalDateTime().plus(amount, unit), zone);
    }

    public ZonedDateTime minus(long amount, TemporalUnit unit) {
        return plus(-amount, unit);
    }

    public ZonedDateTime minusDays(long n) {
        return plus(-n, ChronoUnit.DAYS);
    }

    public ZonedDateTime minusHours(long n) {
        return plus(-n, ChronoUnit.HOURS);
    }

    public ZonedDateTime minusMinutes(long n) {
        return plus(-n, ChronoUnit.MINUTES);
    }

    public ZonedDateTime minusSeconds(long n) {
        return plus(-n, ChronoUnit.SECONDS);
    }

    public ZonedDateTime minusWeeks(long n) {
        return plus(-n, ChronoUnit.WEEKS);
    }

    public ZonedDateTime minusMonths(long n) {
        return plus(-n, ChronoUnit.MONTHS);
    }

    public ZonedDateTime minusYears(long n) {
        return plus(-n, ChronoUnit.YEARS);
    }

    public LocalDateTime toLocalDateTime() {
        return LocalDateTime.ofLocalMillis(millis + zone.offsetAt(millis));
    }

    public LocalDate toLocalDate() {
        return toLocalDateTime().toLocalDate();
    }

    public ZonedDateTime withZoneSameInstant(ZoneId other) {
        return new ZonedDateTime(millis, other);
    }

    public ZoneId getZone() {
        return zone;
    }

    public Instant toInstant() {
        return Instant.ofEpochMilli(millis);
    }

    public long toEpochSecond() {
        return Math.floorDiv(millis, 1000L);
    }

    public boolean equals(Object o) {
        return o instanceof ZonedDateTime && ((ZonedDateTime) o).millis == millis && ((ZonedDateTime) o).zone.equals(zone);
    }

    public int hashCode() {
        return Long.hashCode(millis);
    }

    public String toString() {
        String offset = ZoneOffset.ofTotalSeconds(zone.offsetAt(millis) / 1000).getId();
        return toLocalDateTime() + offset + (zone instanceof ZoneOffset ? "" : "[" + zone + "]");
    }

    public static ZonedDateTime parse(CharSequence text, java.time.format.DateTimeFormatter format) {
        return format.parse(text, ZonedDateTime::from);
    }

    public String format(java.time.format.DateTimeFormatter format) {
        return format.format(this);
    }

    public static ZonedDateTime from(TemporalAccessor from) {
        if (from instanceof ZonedDateTime) return (ZonedDateTime) from;
        ZoneId zone = ZoneId.from(from);
        if (from.isSupported(ChronoField.INSTANT_SECONDS)) return ofInstant(Instant.from(from), zone);
        return ofLocal(LocalDateTime.from(from), zone);
    }

    public static ZonedDateTime of(LocalDateTime at, ZoneId zone) {
        return ofLocal(at, zone);
    }

    public static ZonedDateTime of(LocalDate day, LocalTime time, ZoneId zone) {
        return ofLocal(LocalDateTime.of(day, time), zone);
    }

    public static ZonedDateTime of(int year, int month, int day, int hour, int minute, int second, int nano, ZoneId zone) {
        return ofLocal(LocalDateTime.of(year, month, day, hour, minute, second, nano), zone);
    }

    public ZonedDateTime truncatedTo(TemporalUnit unit) {
        return ofLocal(toLocalDateTime().truncatedTo(unit), zone);
    }

    public ZonedDateTime withZoneSameLocal(ZoneId other) {
        return ofLocal(toLocalDateTime(), other);
    }

    public OffsetDateTime toOffsetDateTime() {
        return new OffsetDateTime(toLocalDateTime(), getOffset());
    }

    public LocalTime toLocalTime() {
        return toLocalDateTime().toLocalTime();
    }

    public ZoneOffset getOffset() {
        return ZoneOffset.ofTotalSeconds(zone.offsetAt(millis) / 1000);
    }

    public ZonedDateTime plusDays(long n) {
        return plus(n, ChronoUnit.DAYS);
    }

    public ZonedDateTime plusHours(long n) {
        return plus(n, ChronoUnit.HOURS);
    }

    public ZonedDateTime plusMinutes(long n) {
        return plus(n, ChronoUnit.MINUTES);
    }

    public ZonedDateTime plusSeconds(long n) {
        return plus(n, ChronoUnit.SECONDS);
    }

    public ZonedDateTime plusWeeks(long n) {
        return plus(n, ChronoUnit.WEEKS);
    }

    public ZonedDateTime plusMonths(long n) {
        return plus(n, ChronoUnit.MONTHS);
    }

    public ZonedDateTime plusYears(long n) {
        return plus(n, ChronoUnit.YEARS);
    }

    public int getYear() {
        return toLocalDateTime().getYear();
    }

    public int getMonthValue() {
        return toLocalDateTime().getMonthValue();
    }

    public Month getMonth() {
        return toLocalDateTime().getMonth();
    }

    public int getDayOfMonth() {
        return toLocalDateTime().getDayOfMonth();
    }

    public int getDayOfYear() {
        return toLocalDateTime().getDayOfYear();
    }

    public DayOfWeek getDayOfWeek() {
        return toLocalDateTime().getDayOfWeek();
    }

    public int getHour() {
        return toLocalDateTime().getHour();
    }

    public int getMinute() {
        return toLocalDateTime().getMinute();
    }

    public int getSecond() {
        return toLocalDateTime().getSecond();
    }

    public int getNano() {
        return toLocalDateTime().getNano();
    }

    public ZonedDateTime withYear(int to) {
        return ofLocal(toLocalDateTime().withYear(to), zone);
    }

    public ZonedDateTime withMonth(int to) {
        return ofLocal(toLocalDateTime().withMonth(to), zone);
    }

    public ZonedDateTime withDayOfMonth(int to) {
        return ofLocal(toLocalDateTime().withDayOfMonth(to), zone);
    }

    public ZonedDateTime withHour(int to) {
        return ofLocal(toLocalDateTime().withHour(to), zone);
    }

    public ZonedDateTime withMinute(int to) {
        return ofLocal(toLocalDateTime().withMinute(to), zone);
    }

    public ZonedDateTime withSecond(int to) {
        return ofLocal(toLocalDateTime().withSecond(to), zone);
    }

    public ZonedDateTime withNano(int to) {
        return ofLocal(toLocalDateTime().withNano(to), zone);
    }

    public long getLong(TemporalField field) {
        if (field == ChronoField.INSTANT_SECONDS) return toEpochSecond();
        if (field == ChronoField.OFFSET_SECONDS) return zone.offsetAt(millis) / 1000;
        return toLocalDateTime().getLong(field);
    }

    public ZonedDateTime plus(java.time.temporal.TemporalAmount amount) {
        return (ZonedDateTime) amount.addTo(this);
    }

    public ZonedDateTime minus(java.time.temporal.TemporalAmount amount) {
        return (ZonedDateTime) amount.subtractFrom(this);
    }
}
