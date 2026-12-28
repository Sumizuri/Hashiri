package java.time;

import java.time.chrono.ChronoLocalDate;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalField;
import java.time.temporal.TemporalUnit;

public final class LocalDate implements ChronoLocalDate {
    private final int year;
    private final int month;
    private final int day;

    private LocalDate(int year, int month, int day) {
        this.year = year;
        this.month = month;
        this.day = day;
    }

    public static LocalDate of(int year, int month, int day) {
        if (month < 1 || month > 12) throw new DateTimeException("Invalid value for MonthOfYear (valid values 1 - 12): " + month);
        if (day < 1 || day > length(year, month)) throw new DateTimeException("Invalid date '" + year + "-" + month + "-" + day + "'");
        return new LocalDate(year, month, day);
    }

    static int length(int year, int month) {
        if (month == 2) return year % 4 == 0 && (year % 100 != 0 || year % 400 == 0) ? 29 : 28;
        return month == 4 || month == 6 || month == 9 || month == 11 ? 30 : 31;
    }

    public static LocalDate now() {
        return LocalDateTime.now().toLocalDate();
    }

    public static final LocalDate MIN = new LocalDate(-999999999, 1, 1);
    public static final LocalDate MAX = new LocalDate(999999999, 12, 31);
    public static final LocalDate EPOCH = new LocalDate(1970, 1, 1);

    public static LocalDate now(ZoneId zone) {
        return LocalDateTime.now(zone).toLocalDate();
    }

    public static LocalDate of(int year, Month month, int day) {
        return of(year, month.getValue(), day);
    }

    public static LocalDate ofYearDay(int year, int day) {
        return of(year, 1, 1).plusDays(day - 1);
    }

    public static LocalDate ofInstant(Instant at, ZoneId zone) {
        return LocalDateTime.ofInstant(at, zone).toLocalDate();
    }

    public static LocalDate from(TemporalAccessor from) {
        return from instanceof LocalDate ? (LocalDate) from : ofEpochDay(from.getLong(ChronoField.EPOCH_DAY));
    }

    public static LocalDate parse(CharSequence text) {
        return LocalDateTime.parse(text + "T00:00").toLocalDate();
    }

    public static LocalDate ofEpochDay(long days) {
        long z = days + 719468;
        long era = Math.floorDiv(z, 146097L);
        int doe = (int) (z - era * 146097);
        int yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365;
        int doy = doe - (365 * yoe + yoe / 4 - yoe / 100);
        int mp = (5 * doy + 2) / 153;
        int month = mp < 10 ? mp + 3 : mp - 9;
        return new LocalDate((int) (yoe + era * 400) + (month <= 2 ? 1 : 0), month, doy - (153 * mp + 2) / 5 + 1);
    }

    public long toEpochDay() {
        int y = month <= 2 ? year - 1 : year;
        int era = Math.floorDiv(y, 400);
        int yoe = y - era * 400;
        int doy = (153 * (month > 2 ? month - 3 : month + 9) + 2) / 5 + day - 1;
        return era * 146097L + (yoe * 365 + yoe / 4 - yoe / 100 + doy) - 719468;
    }

    public LocalDate plusDays(long days) {
        return ofEpochDay(toEpochDay() + days);
    }

    public LocalDate minusDays(long days) {
        return plusDays(-days);
    }

    public LocalDate plusMonths(long months) {
        long at = year * 12L + month - 1 + months;
        int y = (int) Math.floorDiv(at, 12L);
        int m = (int) Math.floorMod(at, 12L) + 1;
        return new LocalDate(y, m, Math.min(day, length(y, m)));
    }

    public LocalDate minusMonths(long months) {
        return plusMonths(-months);
    }

    public LocalDate plusYears(long years) {
        return plusMonths(years * 12);
    }

    public LocalDate minusYears(long years) {
        return plusMonths(-years * 12);
    }

    public LocalDate minus(long amount, TemporalUnit unit) {
        return atStartOfDay().plus(-amount, unit).toLocalDate();
    }

    public LocalDate plus(long amount, TemporalUnit unit) {
        return atStartOfDay().plus(amount, unit).toLocalDate();
    }

    public LocalDateTime atStartOfDay() {
        return LocalDateTime.ofLocalMillis(toEpochDay() * 86400000L);
    }

    public ZonedDateTime atStartOfDay(ZoneId zone) {
        return atStartOfDay().atZone(zone);
    }

    public int getYear() {
        return year;
    }

    public int getMonthValue() {
        return month;
    }

    public int getDayOfMonth() {
        return day;
    }

    public boolean equals(Object o) {
        return o instanceof LocalDate && ((LocalDate) o).toEpochDay() == toEpochDay();
    }

    public int hashCode() {
        return Long.hashCode(toEpochDay());
    }

    public String toString() {
        return String.format("%04d-%02d-%02d", year, month, day);
    }

    public static LocalDate parse(CharSequence text, java.time.format.DateTimeFormatter format) {
        return format.parse(text, LocalDate::from);
    }

    public String format(java.time.format.DateTimeFormatter format) {
        return format.format(this);
    }

    public LocalDateTime atTime(LocalTime time) {
        return LocalDateTime.of(this, time);
    }

    public LocalDateTime atTime(int hour, int minute) {
        return atTime(LocalTime.of(hour, minute));
    }

    public LocalDateTime atTime(int hour, int minute, int second) {
        return atTime(LocalTime.of(hour, minute, second));
    }

    public LocalDate plusWeeks(long weeks) {
        return plusDays(weeks * 7);
    }

    public LocalDate minusWeeks(long weeks) {
        return plusDays(-weeks * 7);
    }

    public LocalDate withDayOfMonth(int to) {
        return of(year, month, to);
    }

    public LocalDate withMonth(int to) {
        return new LocalDate(year, Month.of(to).getValue(), Math.min(day, length(year, to)));
    }

    public LocalDate withYear(int to) {
        return new LocalDate(to, month, Math.min(day, length(to, month)));
    }

    public LocalDate withDayOfYear(int to) {
        return ofYearDay(year, to);
    }

    public Month getMonth() {
        return Month.of(month);
    }

    public DayOfWeek getDayOfWeek() {
        return DayOfWeek.of((int) Math.floorMod(toEpochDay() + 3, 7L) + 1);
    }

    public int getDayOfYear() {
        return (int) (toEpochDay() - new LocalDate(year, 1, 1).toEpochDay()) + 1;
    }

    public int lengthOfMonth() {
        return length(year, month);
    }

    public int lengthOfYear() {
        return isLeapYear() ? 366 : 365;
    }

    public boolean isLeapYear() {
        return length(year, 2) == 29;
    }

    public Period until(ChronoLocalDate end) {
        return Period.between(this, (LocalDate) end);
    }

    public long getLong(TemporalField field) {
        return field instanceof ChronoField ? ((ChronoField) field).isTimeBased() ? missing(field) : ((ChronoField) field).of(toEpochDay() * 86400000L) : field.getFrom(this);
    }

    private static long missing(TemporalField field) {
        throw ChronoField.missing(field);
    }

    public LocalDate plus(java.time.temporal.TemporalAmount amount) {
        return (LocalDate) amount.addTo(this);
    }

    public LocalDate minus(java.time.temporal.TemporalAmount amount) {
        return (LocalDate) amount.subtractFrom(this);
    }
}
