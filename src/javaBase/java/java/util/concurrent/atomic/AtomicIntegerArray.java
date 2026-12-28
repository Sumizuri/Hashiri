package java.util.concurrent.atomic;

public class AtomicIntegerArray {
    private final int[] items;

    public AtomicIntegerArray(int length) {
        items = new int[length];
    }

    public final int length() {
        return items.length;
    }

    public final int get(int at) {
        return items[at];
    }

    public final void set(int at, int value) {
        items[at] = value;
    }

    public final int getAndSet(int at, int value) {
        int old = items[at];
        items[at] = value;
        return old;
    }

    public final boolean compareAndSet(int at, int from, int to) {
        if (items[at] != from) return false;
        items[at] = to;
        return true;
    }

    public final int addAndGet(int at, int by) {
        return items[at] += by;
    }

    public final int incrementAndGet(int at) {
        return ++items[at];
    }

    public final int decrementAndGet(int at) {
        return --items[at];
    }
}
