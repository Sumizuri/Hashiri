package java.util.concurrent.atomic;

public abstract class AtomicIntegerFieldUpdater<T> {
    protected AtomicIntegerFieldUpdater() {
    }

    public static <U> AtomicIntegerFieldUpdater<U> newUpdater(Class<U> type, String name) {
        return new Plain<>(Fields.key(type, name));
    }

    public abstract int get(T target);

    public abstract void set(T target, int value);

    public void lazySet(T target, int value) {
        set(target, value);
    }

    public boolean compareAndSet(T target, int from, int to) {
        if (get(target) != from) return false;
        set(target, to);
        return true;
    }

    public boolean weakCompareAndSet(T target, int from, int to) {
        return compareAndSet(target, from, to);
    }

    public int getAndSet(T target, int value) {
        int old = get(target);
        set(target, value);
        return old;
    }

    public int getAndAdd(T target, int by) {
        int old = get(target);
        set(target, old + by);
        return old;
    }

    public int addAndGet(T target, int by) {
        int next = get(target) + by;
        set(target, next);
        return next;
    }

    public int getAndIncrement(T target) {
        return getAndAdd(target, 1);
    }

    public int getAndDecrement(T target) {
        return getAndAdd(target, -1);
    }

    public int incrementAndGet(T target) {
        return addAndGet(target, 1);
    }

    public int decrementAndGet(T target) {
        return addAndGet(target, -1);
    }

    private static class Plain<T> extends AtomicIntegerFieldUpdater<T> {
        private final String key;

        Plain(String key) {
            this.key = key;
        }

        public int get(T target) {
            return Fields.getInteger(target, key);
        }

        public void set(T target, int value) {
            Fields.setInteger(target, key, value);
        }
    }
}
