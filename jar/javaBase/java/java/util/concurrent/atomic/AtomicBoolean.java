package java.util.concurrent.atomic;

public class AtomicBoolean {
    private volatile boolean value;

    public AtomicBoolean() {
    }

    public AtomicBoolean(boolean value) {
        this.value = value;
    }

    public final boolean get() {
        return value;
    }

    public final void set(boolean next) {
        value = next;
    }

    public final boolean compareAndSet(boolean from, boolean to) {
        if (value != from) return false;
        value = to;
        return true;
    }

    public final boolean getAndSet(boolean next) {
        boolean old = value;
        value = next;
        return old;
    }

    public String toString() {
        return String.valueOf(value);
    }
}
