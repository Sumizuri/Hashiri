package java.util;

public class Date implements Comparable<Date>, Cloneable {
    private long millis;

    public Date() {
        this(System.currentTimeMillis());
    }

    public Date(long millis) {
        this.millis = millis;
    }

    public long getTime() {
        return millis;
    }

    public void setTime(long millis) {
        this.millis = millis;
    }

    public java.time.Instant toInstant() {
        return java.time.Instant.ofEpochMilli(millis);
    }

    public static Date from(java.time.Instant at) {
        return new Date(at.toEpochMilli());
    }

    public boolean before(Date o) {
        return millis < o.millis;
    }

    public boolean after(Date o) {
        return millis > o.millis;
    }

    public int compareTo(Date o) {
        return Long.compare(millis, o.millis);
    }

    public Object clone() {
        return new Date(millis);
    }

    public boolean equals(Object o) {
        return o instanceof Date && ((Date) o).millis == millis;
    }

    public int hashCode() {
        return Long.hashCode(millis);
    }

    public String toString() {
        return new java.text.SimpleDateFormat("EEE MMM dd HH:mm:ss zzz yyyy", Locale.US).format(this);
    }
}
