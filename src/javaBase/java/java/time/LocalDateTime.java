package java.time;

import java.time.chrono.ChronoLocalDateTime;
import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalField;
import java.time.temporal.TemporalUnit;

public final class LocalDateTime implements ChronoLocalDateTime<LocalDate> {
    // The clock time counted as if it were Greenwich time.
    private final long millis;

    private LocalDateTime(long millis) {
        this.millis = millis;
    }

    static LocalDateTime ofLocalMillis(long millis) {
        return new LocalDateTime(millis);
    }

    static LocalDateTime ofMillis(long millis) {
        return new LocalDateTime(millis);
    }

    long localMillis() {
        return millis;
    }

    public static LocalDateTime now() {
        long now = System.currentTimeMillis();
        return new LocalDateTime(now + ZoneId.systemDefault().offsetAt(now));
    }

    public static LocalDateTime of(int year, int month, int day, int hour, int minute) {
        return of(year, month, day, hour, minute, 0);
    }

    public static LocalDateTime of(int year, int month, int day, int hour, int minute, int second) {
        return new LocalDateTime(LocalDate.of(year, month, day).toEpochDay() * 86400000L + (hour * 3600L + minute * 60L + second) * 1000L);
    }

    public static LocalDateTime ofInstant(Instant at, ZoneId zone) {
        return new LocalDateTime(at.toEpochMilli() + zone.offsetAt(at.toEpochMilli()));
    }

    public static LocalDateTime parse(CharSequence text) {
        String s = text.toString();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(\\d{4})-(\\d\\d)-(\\d\\d)T(\\d\\d):(\\d\\d)(?::(\\d\\d)(?:\\.(\\d+))?)?").matcher(s);
        if (!m.matches()) throw new java.time.format.DateTimeParseException("Text '" + s + "' could not be parsed", s, 0);
        int second = m.group(6) == null ? 0 : Integer.parseInt(m.group(6));
        LocalDateTime at = of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)), Integer.parseInt(m.group(4)), Integer.parseInt(m.group(5)), second);
        return m.group(7) == null ? at : new LocalDateTime(at.millis + Integer.parseInt((m.group(7) + "00").substring(0, 3)));
    }

    public LocalDateTime plus(long amount, TemporalUnit unit) {
        ChronoUnit u = (ChronoUnit) unit;
        if (u.months == 0) return new LocalDateTime(millis + amount * u.millis);
        long day = toLocalDate().plusMonths(amount * u.months).toEpochDay();
        return new LocalDateTime(day * 86400000L + Math.floorMod(millis, 86400000L));
    }

    public LocalDateTime minus(long amount, TemporalUnit unit) {
        return plus(-amount, unit);
    }

    public LocalDateTime plusDays(long n) {
        return plus(n, ChronoUnit.DAYS);
    }

    public LocalDateTime minusDays(long n) {
        return plus(-n, ChronoUnit.DAYS);
    }

    public LocalDateTime minusHours(long n) {
        return plus(-n, ChronoUnit.HOURS);
    }

    public LocalDateTime minusMinutes(long n) {
        return plus(-n, ChronoUnit.MINUTES);
    }

    public LocalDateTime minusSeconds(long n) {
        return plus(-n, ChronoUnit.SECONDS);
    }

    public LocalDateTime minusWeeks(long n) {
        return plus(-n, ChronoUnit.WEEKS);
    }

    public LocalDateTime minusMonths(long n) {
        return plus(-n, ChronoUnit.MONTHS);
    }

    public LocalDateTime minusYears(long n) {
        return plus(-n, ChronoUnit.YEARS);
    }

    public LocalDate toLocalDate() {
        return LocalDate.ofEpochDay(Math.floorDiv(millis, 86400000L));
    }

    public ZonedDateTime atZone(ZoneId zone) {
        return ZonedDateTime.ofLocal(this, zone);
    }

    public OffsetDateTime atOffset(ZoneOffset offset) {
        return new OffsetDateTime(this, offset);
    }

    public Instant toInstant(ZoneOffset offset) {
        return Instant.ofEpochMilli(millis - offset.getTotalSeconds() * 1000L);
    }

    public int getYear() {
        return toLocalDate().getYear();
    }

    public int getMonthValue() {
        return toLocalDate().getMonthValue();
    }

    public int getDayOfMonth() {
        return toLocalDate().getDayOfMonth();
    }

    public int getHour() {
        return (int) (Math.floorMod(millis, 86400000L) / 3600000L);
    }

    public int getMinute() {
        return (int) (Math.floorMod(millis, 3600000L) / 60000L);
    }

    public int getSecond() {
        return (int) (Math.floorMod(millis, 60000L) / 1000L);
    }

    public boolean equals(Object o) {
        return o instanceof LocalDateTime && ((LocalDateTime) o).millis == millis;
    }

    public int hashCode() {
        return Long.hashCode(millis);
    }

    public String toString() {
        return toLocalDate() + "T" + toLocalTime();
    }

    public LocalDateTime plusMonths(long n) {
        return plus(n, ChronoUnit.MONTHS);
    }

    public LocalDateTime plusSeconds(long n) {
        return plus(n, ChronoUnit.SECONDS);
    }

    public LocalDateTime plusMillis(long n) {
        return plus(n, ChronoUnit.MILLIS);
    }

    public static LocalDateTime parse(CharSequence text, java.time.format.DateTimeFormatter format) {
        return format.parse(text, LocalDateTime::from);
    }

    public String format(java.time.format.DateTimeFormatter format) {
        return format.format(this);
    }

    public static LocalDateTime now(ZoneId zone) {
        long now = System.currentTimeMillis();
        return new LocalDateTime(now + zone.offsetAt(now));
    }

    public static LocalDateTime of(LocalDate day, LocalTime time) {
        return new LocalDateTime(day.toEpochDay() * 86400000L + time.millis());
    }

    public static LocalDateTime of(int year, int month, int day, int hour, int minute, int second, int nano) {
        return of(year, month, day, hour, minute, second).plusMillis(nano / 1000000);
    }

    public static LocalDateTime of(int year, Month month, int day, int hour, int minute) {
        return of(year, month.getValue(), day, hour, minute);
    }

    public static LocalDateTime of(int year, Month month, int day, int hour, int minute, int second) {
        return of(year, month.getValue(), day, hour, minute, second);
    }

    public static LocalDateTime ofEpochSecond(long seconds, int nano, ZoneOffset offset) {
        return new LocalDateTime((seconds + offset.getTotalSeconds()) * 1000 + nano / 1000000);
    }

    public static LocalDateTime from(TemporalAccessor from) {
        if (from instanceof LocalDateTime) return (LocalDateTime) from;
        return new LocalDateTime(from.getLong(ChronoField.EPOCH_DAY) * 86400000L + from.getLong(ChronoField.MILLI_OF_DAY));
    }

    public LocalDateTime truncatedTo(TemporalUnit unit) {
        return new LocalDateTime(((ChronoUnit) unit).cut(millis));
    }

    public LocalTime toLocalTime() {
        return LocalTime.ofMillis(millis);
    }

    public long toEpochSecond(ZoneOffset offset) {
        return Math.floorDiv(millis, 1000L) - offset.getTotalSeconds();
    }

    public LocalDateTime plusHours(long n) {
        return plus(n, ChronoUnit.HOURS);
    }

    public LocalDateTime plusMinutes(long n) {
        return plus(n, ChronoUnit.MINUTES);
    }

    public LocalDateTime plusWeeks(long n) {
        return plus(n, ChronoUnit.WEEKS);
    }

    public LocalDateTime plusYears(long n) {
        return plus(n, ChronoUnit.YEARS);
    }

    public LocalDateTime withYear(int to) {
        return of(toLocalDate().withYear(to), toLocalTime());
    }

    public LocalDateTime withMonth(int to) {
        return of(toLocalDate().withMonth(to), toLocalTime());
    }

    public LocalDateTime withDayOfMonth(int to) {
        return of(toLocalDate().withDayOfMonth(to), toLocalTime());
    }

    public LocalDateTime withHour(int to) {
        return plusHours(to - getHour());
    }

    public LocalDateTime withMinute(int to) {
        return plusMinutes(to - getMinute());
    }

    public LocalDateTime withSecond(int to) {
        return plusSeconds(to - getSecond());
    }

    public LocalDateTime withNano(int to) {
        return new LocalDateTime(Math.floorDiv(millis, 1000L) * 1000 + to / 1000000);
    }

    public int getNano() {
        return (int) Math.floorMod(millis, 1000L) * 1000000;
    }

    public Month getMonth() {
        return toLocalDate().getMonth();
    }

    public DayOfWeek getDayOfWeek() {
        return toLocalDate().getDayOfWeek();
    }

    public int getDayOfYear() {
        return toLocalDate().getDayOfYear();
    }

    public long getLong(TemporalField field) {
        return field instanceof ChronoField ? ((ChronoField) field).of(millis) : field.getFrom(this);
    }

    public LocalDateTime plus(java.time.temporal.TemporalAmount amount) {
        return (LocalDateTime) amount.addTo(this);
    }

    public LocalDateTime minus(java.time.temporal.TemporalAmount amount) {
        return (LocalDateTime) amount.subtractFrom(this);
    }
}
