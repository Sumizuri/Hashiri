package java.util.concurrent.atomic;

public class AtomicReference<V> {
    private volatile V value;

    public AtomicReference() {
    }

    public AtomicReference(V value) {
        this.value = value;
    }

    public final V get() {
        return value;
    }

    public final void set(V next) {
        value = next;
    }

    public final void lazySet(V next) {
        value = next;
    }

    public final boolean compareAndSet(V from, V to) {
        if (value != from) return false;
        value = to;
        return true;
    }

    public final V getAndSet(V next) {
        V old = value;
        value = next;
        return old;
    }

    public String toString() {
        return String.valueOf(value);
    }
}
