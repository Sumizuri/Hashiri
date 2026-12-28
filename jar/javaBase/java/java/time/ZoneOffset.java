package java.time;

public final class ZoneOffset extends ZoneId {
    public static final ZoneOffset UTC = new ZoneOffset(0);
    private final int seconds;

    private ZoneOffset(int seconds) {
        super(name(seconds));
        this.seconds = seconds;
    }

    private static String two(int n) {
        return n < 10 ? "0" + n : "" + n;
    }

    private static String name(int seconds) {
        if (seconds == 0) return "Z";
        int size = Math.abs(seconds);
        return (seconds < 0 ? "-" : "+") + two(size / 3600) + ":" + two(size / 60 % 60);
    }

    public static ZoneOffset ofTotalSeconds(int seconds) {
        return new ZoneOffset(seconds);
    }

    public static ZoneOffset ofHours(int hours) {
        return new ZoneOffset(hours * 3600);
    }

    public static ZoneOffset ofHoursMinutes(int hours, int minutes) {
        return new ZoneOffset(hours * 3600 + minutes * 60);
    }

    public static ZoneOffset of(String text) {
        if (text.equals("Z")) return UTC;
        String digits = text.substring(1).replace(":", "");
        int hours = Integer.parseInt(digits.substring(0, Math.min(2, digits.length())));
        int minutes = digits.length() >= 4 ? Integer.parseInt(digits.substring(2, 4)) : 0;
        int seconds = hours * 3600 + minutes * 60;
        return new ZoneOffset(text.charAt(0) == '-' ? -seconds : seconds);
    }

    public int getTotalSeconds() {
        return seconds;
    }

    public int offsetAt(long millis) {
        return seconds * 1000;
    }
}
