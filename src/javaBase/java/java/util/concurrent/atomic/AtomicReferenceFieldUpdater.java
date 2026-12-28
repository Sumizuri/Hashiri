package java.util.concurrent.atomic;

public abstract class AtomicReferenceFieldUpdater<T, V> {
    protected AtomicReferenceFieldUpdater() {
    }

    public static <U, W> AtomicReferenceFieldUpdater<U, W> newUpdater(Class<U> type, Class<W> value, String name) {
        return new Plain<>(Fields.key(type, name));
    }

    public abstract V get(T target);

    public abstract void set(T target, V value);

    public void lazySet(T target, V value) {
        set(target, value);
    }

    public boolean compareAndSet(T target, V from, V to) {
        if (get(target) != from) return false;
        set(target, to);
        return true;
    }

    public boolean weakCompareAndSet(T target, V from, V to) {
        return compareAndSet(target, from, to);
    }

    public V getAndSet(T target, V value) {
        V old = get(target);
        set(target, value);
        return old;
    }

    private static class Plain<T, V> extends AtomicReferenceFieldUpdater<T, V> {
        private final String key;

        Plain(String key) {
            this.key = key;
        }

        @SuppressWarnings("unchecked")
        public V get(T target) {
            return (V) Fields.get(target, key);
        }

        public void set(T target, V value) {
            Fields.set(target, key, value);
        }
    }
}
