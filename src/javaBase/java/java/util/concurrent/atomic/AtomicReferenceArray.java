package java.util.concurrent.atomic;

public class AtomicReferenceArray<E> {
    private final Object[] items;

    public AtomicReferenceArray(int length) {
        items = new Object[length];
    }

    public final int length() {
        return items.length;
    }

    @SuppressWarnings("unchecked")
    public final E get(int at) {
        return (E) items[at];
    }

    public final void set(int at, E value) {
        items[at] = value;
    }

    public final void lazySet(int at, E value) {
        items[at] = value;
    }

    public final E getAndSet(int at, E value) {
        E old = get(at);
        items[at] = value;
        return old;
    }

    public final boolean compareAndSet(int at, E from, E to) {
        if (items[at] != from) return false;
        items[at] = to;
        return true;
    }
}
