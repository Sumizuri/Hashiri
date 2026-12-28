package java.util.concurrent;

public enum TimeUnit {
    NANOSECONDS(1L), MICROSECONDS(1000L), MILLISECONDS(1000000L), SECONDS(1000000000L), MINUTES(60000000000L), HOURS(3600000000000L), DAYS(86400000000000L);

    private final long nanos;

    TimeUnit(long nanos) {
        this.nanos = nanos;
    }

    private long to(long d, TimeUnit unit) {
        if (nanos <= unit.nanos) return d / (unit.nanos / nanos);
        long by = nanos / unit.nanos;
        long out = d * by;
        if (d != 0 && out / by != d) return d > 0 ? Long.MAX_VALUE : Long.MIN_VALUE;
        return out;
    }

    public long convert(long d, TimeUnit from) {
        return from.to(d, this);
    }

    public long toNanos(long d) {
        return to(d, NANOSECONDS);
    }

    public long toMicros(long d) {
        return to(d, MICROSECONDS);
    }

    public long toMillis(long d) {
        return to(d, MILLISECONDS);
    }

    public long toSeconds(long d) {
        return to(d, SECONDS);
    }

    public long toMinutes(long d) {
        return to(d, MINUTES);
    }

    public long toHours(long d) {
        return to(d, HOURS);
    }

    public long toDays(long d) {
        return to(d, DAYS);
    }

    public void sleep(long d) throws InterruptedException {
        Thread.sleep(toMillis(d));
    }
}
