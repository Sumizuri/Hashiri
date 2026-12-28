package java.util;

public abstract class AbstractList<E> extends AbstractCollection<E> implements List<E> {
    protected transient int modCount = 0;

    protected AbstractList() {
    }

    public boolean add(E e) {
        add(size(), e);
        return true;
    }

    public E set(int index, E element) {
        throw new UnsupportedOperationException();
    }

    public void add(int index, E element) {
        throw new UnsupportedOperationException();
    }

    public E remove(int index) {
        throw new UnsupportedOperationException();
    }

    public int indexOf(Object o) {
        for (int i = 0; i < size(); i++) if (Objects.equals(o, get(i))) return i;
        return -1;
    }

    public int lastIndexOf(Object o) {
        for (int i = size() - 1; i >= 0; i--) if (Objects.equals(o, get(i))) return i;
        return -1;
    }

    public void clear() {
        removeRange(0, size());
    }

    protected void removeRange(int from, int to) {
        for (int i = to - 1; i >= from; i--) remove(i);
    }

    public boolean addAll(int index, Collection<? extends E> c) {
        for (E e : c) add(index++, e);
        return !c.isEmpty();
    }

    public Iterator<E> iterator() {
        return new Steps(0);
    }

    public ListIterator<E> listIterator() {
        return new Steps(0);
    }

    public ListIterator<E> listIterator(int index) {
        if (index < 0 || index > size()) throw new IndexOutOfBoundsException("Index: " + index);
        return new Steps(index);
    }

    public List<E> subList(int from, int to) {
        if (from < 0 || to > size()) throw new IndexOutOfBoundsException("fromIndex: " + from + ", toIndex: " + to + ", size: " + size());
        if (from > to) throw new IllegalArgumentException("fromIndex: " + from + " > toIndex: " + to);
        return new Part<>(this, from, to - from);
    }

    public boolean equals(Object o) {
        if (o == this) return true;
        if (!(o instanceof List)) return false;
        List<?> other = (List<?>) o;
        if (other.size() != size()) return false;
        Iterator<?> it = other.iterator();
        for (E e : this) if (!it.hasNext() || !Objects.equals(e, it.next())) return false;
        return true;
    }

    public int hashCode() {
        int hash = 1;
        for (E e : this) hash = 31 * hash + Objects.hashCode(e);
        return hash;
    }

    private class Steps implements ListIterator<E> {
        private int at;
        private int last = -1;
        private int seen = modCount;

        Steps(int at) {
            this.at = at;
        }

        private void check() {
            if (seen != modCount) throw new ConcurrentModificationException();
        }

        public boolean hasNext() {
            return at != size();
        }

        public E next() {
            check();
            if (at >= size()) throw new NoSuchElementException();
            last = at;
            return get(at++);
        }

        public boolean hasPrevious() {
            return at != 0;
        }

        public E previous() {
            check();
            if (at <= 0) throw new NoSuchElementException();
            last = --at;
            return get(at);
        }

        public int nextIndex() {
            return at;
        }

        public int previousIndex() {
            return at - 1;
        }

        public void remove() {
            if (last < 0) throw new IllegalStateException();
            check();
            AbstractList.this.remove(last);
            if (last < at) at--;
            last = -1;
            seen = modCount;
        }

        public void set(E e) {
            if (last < 0) throw new IllegalStateException();
            AbstractList.this.set(last, e);
            seen = modCount;
        }

        public void add(E e) {
            check();
            AbstractList.this.add(at++, e);
            last = -1;
            seen = modCount;
        }
    }

    private static class Part<E> extends AbstractList<E> implements RandomAccess {
        private final AbstractList<E> whole;
        private final int from;
        private int size;

        Part(AbstractList<E> whole, int from, int size) {
            this.whole = whole;
            this.from = from;
            this.size = size;
            this.modCount = whole.modCount;
        }

        private void check(int index, int limit) {
            if (index < 0 || index >= limit) throw new IndexOutOfBoundsException("Index: " + index + ", Size: " + size);
            if (whole.modCount != modCount) throw new ConcurrentModificationException();
        }

        public int size() {
            return size;
        }

        public E get(int index) {
            check(index, size);
            return whole.get(from + index);
        }

        public E set(int index, E e) {
            check(index, size);
            return whole.set(from + index, e);
        }

        public void add(int index, E e) {
            check(index, size + 1);
            whole.add(from + index, e);
            modCount = whole.modCount;
            size++;
        }

        public E remove(int index) {
            check(index, size);
            E old = whole.remove(from + index);
            modCount = whole.modCount;
            size--;
            return old;
        }
    }
}
