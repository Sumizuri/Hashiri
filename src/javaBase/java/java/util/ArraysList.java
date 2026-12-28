package java.util;

// A list that shares its items with an array.
class ArraysList<E> extends AbstractList<E> implements RandomAccess {
    private final E[] items;

    ArraysList(E[] items) {
        this.items = Objects.requireNonNull(items);
    }

    public int size() {
        return items.length;
    }

    public E get(int index) {
        return items[index];
    }

    public E set(int index, E e) {
        E old = items[index];
        items[index] = e;
        return old;
    }

    public Object[] toArray() {
        return Arrays.copyOf(items, items.length, Object[].class);
    }
}
