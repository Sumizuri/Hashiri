package java.util.concurrent.atomic;

public abstract class AtomicLongFieldUpdater<T> {
    protected AtomicLongFieldUpdater() {
    }

    public static <U> AtomicLongFieldUpdater<U> newUpdater(Class<U> type, String name) {
        return new Plain<>(Fields.key(type, name));
    }

    public abstract long get(T target);

    public abstract void set(T target, long value);

    public void lazySet(T target, long value) {
        set(target, value);
    }

    public boolean compareAndSet(T target, long from, long to) {
        if (get(target) != from) return false;
        set(target, to);
        return true;
    }

    public boolean weakCompareAndSet(T target, long from, long to) {
        return compareAndSet(target, from, to);
    }

    public long getAndSet(T target, long value) {
        long old = get(target);
        set(target, value);
        return old;
    }

    public long getAndAdd(T target, long by) {
        long old = get(target);
        set(target, old + by);
        return old;
    }

    public long addAndGet(T target, long by) {
        long next = get(target) + by;
        set(target, next);
        return next;
    }

    public long getAndIncrement(T target) {
        return getAndAdd(target, 1);
    }

    public long getAndDecrement(T target) {
        return getAndAdd(target, -1);
    }

    public long incrementAndGet(T target) {
        return addAndGet(target, 1);
    }

    public long decrementAndGet(T target) {
        return addAndGet(target, -1);
    }

    private static class Plain<T> extends AtomicLongFieldUpdater<T> {
        private final String key;

        Plain(String key) {
            this.key = key;
        }

        public long get(T target) {
            return Fields.getLong(target, key);
        }

        public void set(T target, long value) {
            Fields.setLong(target, key, value);
        }
    }
}
