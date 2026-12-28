package java.util.concurrent.atomic;

public class AtomicLongArray {
    private final long[] items;

    public AtomicLongArray(int length) {
        items = new long[length];
    }

    public final int length() {
        return items.length;
    }

    public final long get(int at) {
        return items[at];
    }

    public final void set(int at, long value) {
        items[at] = value;
    }

    public final long getAndSet(int at, long value) {
        long old = items[at];
        items[at] = value;
        return old;
    }

    public final boolean compareAndSet(int at, long from, long to) {
        if (items[at] != from) return false;
        items[at] = to;
        return true;
    }

    public final long addAndGet(int at, long by) {
        return items[at] += by;
    }

    public final long incrementAndGet(int at) {
        return ++items[at];
    }

    public final long decrementAndGet(int at) {
        return --items[at];
    }
}
