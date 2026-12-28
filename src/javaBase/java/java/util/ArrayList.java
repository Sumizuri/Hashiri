package java.util;

public class ArrayList<E> extends AbstractList<E> implements RandomAccess, Cloneable {
    private Object[] items;
    private int size;

    public ArrayList() {
        items = new Object[8];
    }

    public ArrayList(int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("Illegal Capacity: " + capacity);
        items = new Object[capacity];
    }

    public ArrayList(Collection<? extends E> c) {
        Object[] from = c.toArray();
        items = Arrays.copyOf(from, from.length);
        size = items.length;
    }

    private void room(int wanted) {
        if (wanted > items.length) items = Arrays.copyOf(items, Math.max(wanted, items.length + (items.length >> 1) + 8));
    }

    private RuntimeException outside(int index) {
        return new IndexOutOfBoundsException("Index " + index + " out of bounds for length " + size);
    }

    public void ensureCapacity(int wanted) {
        room(wanted);
    }

    public void trimToSize() {
        items = Arrays.copyOf(items, size);
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    @SuppressWarnings("unchecked")
    public E get(int index) {
        if (index < 0 || index >= size) throw outside(index);
        return (E) items[index];
    }

    @SuppressWarnings("unchecked")
    public E set(int index, E e) {
        if (index < 0 || index >= size) throw outside(index);
        E old = (E) items[index];
        items[index] = e;
        return old;
    }

    public boolean add(E e) {
        modCount++;
        room(size + 1);
        items[size++] = e;
        return true;
    }

    public void add(int index, E e) {
        if (index < 0 || index > size) throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + size);
        modCount++;
        room(size + 1);
        System.arraycopy(items, index, items, index + 1, size - index);
        items[index] = e;
        size++;
    }

    public E remove(int index) {
        E old = get(index);
        removeRange(index, index + 1);
        return old;
    }

    public boolean remove(Object o) {
        int at = indexOf(o);
        if (at < 0) return false;
        removeRange(at, at + 1);
        return true;
    }

    protected void removeRange(int from, int to) {
        modCount++;
        System.arraycopy(items, to, items, from, size - to);
        int next = size - (to - from);
        for (int i = next; i < size; i++) items[i] = null;
        size = next;
    }

    public boolean addAll(Collection<? extends E> c) {
        return addAll(size, c);
    }

    public boolean addAll(int index, Collection<? extends E> c) {
        if (index < 0 || index > size) throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + size);
        Object[] more = c.toArray();
        modCount++;
        room(size + more.length);
        System.arraycopy(items, index, items, index + more.length, size - index);
        System.arraycopy(more, 0, items, index, more.length);
        size += more.length;
        return more.length != 0;
    }

    public Object[] toArray() {
        return Arrays.copyOf(items, size);
    }

    @SuppressWarnings("unchecked")
    public <T> T[] toArray(T[] a) {
        T[] out = a.length >= size ? a : Arrays.copyOf(a, size);
        System.arraycopy(items, 0, out, 0, size);
        if (out.length > size) out[size] = null;
        return out;
    }

    public Object clone() {
        return new ArrayList<>(this);
    }
}
