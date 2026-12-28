package java.time;

import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;
import java.time.temporal.Temporal;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalField;
import java.time.temporal.TemporalUnit;

public final class OffsetDateTime implements Temporal, Comparable<OffsetDateTime> {
    private final LocalDateTime local;
    private final ZoneOffset offset;

    OffsetDateTime(LocalDateTime local, ZoneOffset offset) {
        this.local = local;
        this.offset = offset;
    }

    public static OffsetDateTime parse(CharSequence text) {
        String s = text.toString();
        int at = s.endsWith("Z") ? s.length() - 1 : Math.max(s.lastIndexOf('+'), s.lastIndexOf('-'));
        if (at < 10) throw new java.time.format.DateTimeParseException("Text '" + s + "' could not be parsed", s, 0);
        return new OffsetDateTime(LocalDateTime.parse(s.substring(0, at)), ZoneOffset.of(s.substring(at)));
    }

    public OffsetDateTime plus(long amount, TemporalUnit unit) {
        return new OffsetDateTime(local.plus(amount, unit), offset);
    }

    public OffsetDateTime minus(long amount, TemporalUnit unit) {
        return plus(-amount, unit);
    }

    public ZoneOffset getOffset() {
        return offset;
    }

    public LocalDateTime toLocalDateTime() {
        return local;
    }

    public Instant toInstant() {
        return local.toInstant(offset);
    }

    public int compareTo(OffsetDateTime o) {
        return toInstant().compareTo(o.toInstant());
    }

    public String toString() {
        return local.toString() + offset;
    }

    public static OffsetDateTime parse(CharSequence text, java.time.format.DateTimeFormatter format) {
        return format.parse(text, OffsetDateTime::from);
    }

    public String format(java.time.format.DateTimeFormatter format) {
        return format.format(this);
    }

    public static OffsetDateTime from(TemporalAccessor from) {
        return from instanceof OffsetDateTime ? (OffsetDateTime) from : ZonedDateTime.from(from).toOffsetDateTime();
    }

    public static OffsetDateTime now() {
        return ZonedDateTime.now().toOffsetDateTime();
    }

    public static OffsetDateTime now(ZoneId zone) {
        return ZonedDateTime.now(zone).toOffsetDateTime();
    }

    public static OffsetDateTime of(LocalDateTime at, ZoneOffset offset) {
        return new OffsetDateTime(at, offset);
    }

    public static OffsetDateTime of(int year, int month, int day, int hour, int minute, int second, int nano, ZoneOffset offset) {
        return new OffsetDateTime(LocalDateTime.of(year, month, day, hour, minute, second, nano), offset);
    }

    public static OffsetDateTime ofInstant(Instant at, ZoneId zone) {
        return ZonedDateTime.ofInstant(at, zone).toOffsetDateTime();
    }

    public OffsetDateTime truncatedTo(TemporalUnit unit) {
        return new OffsetDateTime(local.truncatedTo(unit), offset);
    }

    public ZonedDateTime toZonedDateTime() {
        return ZonedDateTime.ofInstant(toInstant(), offset);
    }

    public ZonedDateTime atZoneSameInstant(ZoneId zone) {
        return ZonedDateTime.ofInstant(toInstant(), zone);
    }

    public OffsetDateTime withOffsetSameInstant(ZoneOffset to) {
        return ofInstant(toInstant(), to);
    }

    public LocalDate toLocalDate() {
        return local.toLocalDate();
    }

    public LocalTime toLocalTime() {
        return local.toLocalTime();
    }

    public long toEpochSecond() {
        return local.toEpochSecond(offset);
    }

    public OffsetDateTime plusDays(long n) {
        return plus(n, ChronoUnit.DAYS);
    }

    public OffsetDateTime minusDays(long n) {
        return plus(-n, ChronoUnit.DAYS);
    }

    public OffsetDateTime plusHours(long n) {
        return plus(n, ChronoUnit.HOURS);
    }

    public OffsetDateTime minusHours(long n) {
        return plus(-n, ChronoUnit.HOURS);
    }

    public OffsetDateTime plusMinutes(long n) {
        return plus(n, ChronoUnit.MINUTES);
    }

    public OffsetDateTime minusMinutes(long n) {
        return plus(-n, ChronoUnit.MINUTES);
    }

    public OffsetDateTime plusSeconds(long n) {
        return plus(n, ChronoUnit.SECONDS);
    }

    public OffsetDateTime minusSeconds(long n) {
        return plus(-n, ChronoUnit.SECONDS);
    }

    public OffsetDateTime plusWeeks(long n) {
        return plus(n, ChronoUnit.WEEKS);
    }

    public OffsetDateTime minusWeeks(long n) {
        return plus(-n, ChronoUnit.WEEKS);
    }

    public OffsetDateTime plusMonths(long n) {
        return plus(n, ChronoUnit.MONTHS);
    }

    public OffsetDateTime minusMonths(long n) {
        return plus(-n, ChronoUnit.MONTHS);
    }

    public OffsetDateTime plusYears(long n) {
        return plus(n, ChronoUnit.YEARS);
    }

    public OffsetDateTime minusYears(long n) {
        return plus(-n, ChronoUnit.YEARS);
    }

    public int getYear() {
        return local.getYear();
    }

    public int getMonthValue() {
        return local.getMonthValue();
    }

    public Month getMonth() {
        return local.getMonth();
    }

    public int getDayOfMonth() {
        return local.getDayOfMonth();
    }

    public DayOfWeek getDayOfWeek() {
        return local.getDayOfWeek();
    }

    public int getHour() {
        return local.getHour();
    }

    public int getMinute() {
        return local.getMinute();
    }

    public int getSecond() {
        return local.getSecond();
    }

    public int getNano() {
        return local.getNano();
    }

    public boolean isAfter(OffsetDateTime o) {
        return compareTo(o) > 0;
    }

    public boolean isBefore(OffsetDateTime o) {
        return compareTo(o) < 0;
    }

    public boolean isEqual(OffsetDateTime o) {
        return compareTo(o) == 0;
    }

    public boolean equals(Object o) {
        return o instanceof OffsetDateTime && ((OffsetDateTime) o).local.equals(local) && ((OffsetDateTime) o).offset.equals(offset);
    }

    public int hashCode() {
        return local.hashCode() ^ offset.hashCode();
    }

    public long getLong(TemporalField field) {
        if (field == ChronoField.INSTANT_SECONDS) return toEpochSecond();
        if (field == ChronoField.OFFSET_SECONDS) return offset.getTotalSeconds();
        return local.getLong(field);
    }

    public OffsetDateTime plus(java.time.temporal.TemporalAmount amount) {
        return (OffsetDateTime) amount.addTo(this);
    }

    public OffsetDateTime minus(java.time.temporal.TemporalAmount amount) {
        return (OffsetDateTime) amount.subtractFrom(this);
    }
}
