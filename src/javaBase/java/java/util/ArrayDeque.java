package java.util;

public class ArrayDeque<E> extends AbstractCollection<E> implements Deque<E>, Cloneable {
    private Object[] items;
    private int head;
    private int size;

    public ArrayDeque() {
        this(16);
    }

    public ArrayDeque(int capacity) {
        items = new Object[Math.max(capacity, 1)];
    }

    public ArrayDeque(Collection<? extends E> c) {
        this(c.size());
        addAll(c);
    }

    private int place(int index) {
        int at = head + index;
        return at >= items.length ? at - items.length : at;
    }

    private void room() {
        if (size < items.length) return;
        Object[] more = new Object[items.length * 2];
        for (int i = 0; i < size; i++) more[i] = items[place(i)];
        items = more;
        head = 0;
    }

    @SuppressWarnings("unchecked")
    private E at(int index) {
        return (E) items[place(index)];
    }

    private E found(E e) {
        if (e == null) throw new NoSuchElementException();
        return e;
    }

    public int size() {
        return size;
    }

    public void addFirst(E e) {
        Objects.requireNonNull(e);
        room();
        head = head == 0 ? items.length - 1 : head - 1;
        items[head] = e;
        size++;
    }

    public void addLast(E e) {
        Objects.requireNonNull(e);
        room();
        items[place(size)] = e;
        size++;
    }

    public boolean offerFirst(E e) {
        addFirst(e);
        return true;
    }

    public boolean offerLast(E e) {
        addLast(e);
        return true;
    }

    public E pollFirst() {
        if (size == 0) return null;
        E e = at(0);
        items[head] = null;
        head = place(1);
        size--;
        return e;
    }

    public E pollLast() {
        if (size == 0) return null;
        E e = at(size - 1);
        items[place(size - 1)] = null;
        size--;
        return e;
    }

    public E removeFirst() {
        return found(pollFirst());
    }

    public E removeLast() {
        return found(pollLast());
    }

    public E peekFirst() {
        return size == 0 ? null : at(0);
    }

    public E peekLast() {
        return size == 0 ? null : at(size - 1);
    }

    public E getFirst() {
        return found(peekFirst());
    }

    public E getLast() {
        return found(peekLast());
    }

    public boolean add(E e) {
        addLast(e);
        return true;
    }

    public boolean offer(E e) {
        return offerLast(e);
    }

    public E remove() {
        return removeFirst();
    }

    public E poll() {
        return pollFirst();
    }

    public E element() {
        return getFirst();
    }

    public E peek() {
        return peekFirst();
    }

    public void push(E e) {
        addFirst(e);
    }

    public E pop() {
        return removeFirst();
    }

    public void clear() {
        items = new Object[16];
        head = 0;
        size = 0;
    }

    private void removeAt(int index) {
        for (int i = index; i < size - 1; i++) items[place(i)] = items[place(i + 1)];
        items[place(size - 1)] = null;
        size--;
    }

    public Iterator<E> iterator() {
        return new Steps(0, 1);
    }

    public Iterator<E> descendingIterator() {
        return new Steps(size - 1, -1);
    }

    private class Steps implements Iterator<E> {
        private int at;
        private final int by;
        private int last = -1;

        Steps(int at, int by) {
            this.at = at;
            this.by = by;
        }

        public boolean hasNext() {
            return at >= 0 && at < size;
        }

        public E next() {
            if (!hasNext()) throw new NoSuchElementException();
            last = at;
            at += by;
            return ArrayDeque.this.at(last);
        }

        public void remove() {
            if (last < 0) throw new IllegalStateException();
            removeAt(last);
            if (by > 0) at--;
            last = -1;
        }
    }
}
