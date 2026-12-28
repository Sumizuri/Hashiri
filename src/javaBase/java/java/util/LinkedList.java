package java.util;

public class LinkedList<E> extends ArrayList<E> implements Deque<E> {
    public LinkedList() {
    }

    public LinkedList(Collection<? extends E> c) {
        super(c);
    }

    private void some() {
        if (isEmpty()) throw new NoSuchElementException();
    }

    public void addFirst(E e) {
        add(0, e);
    }

    public void addLast(E e) {
        add(e);
    }

    public boolean offerFirst(E e) {
        add(0, e);
        return true;
    }

    public boolean offerLast(E e) {
        return add(e);
    }

    public E removeFirst() {
        some();
        return remove(0);
    }

    public E removeLast() {
        some();
        return remove(size() - 1);
    }

    public E pollFirst() {
        return isEmpty() ? null : remove(0);
    }

    public E pollLast() {
        return isEmpty() ? null : remove(size() - 1);
    }

    public E getFirst() {
        some();
        return get(0);
    }

    public E getLast() {
        some();
        return get(size() - 1);
    }

    public E peekFirst() {
        return isEmpty() ? null : get(0);
    }

    public E peekLast() {
        return isEmpty() ? null : get(size() - 1);
    }

    public boolean offer(E e) {
        return add(e);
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
        add(0, e);
    }

    public E pop() {
        return removeFirst();
    }

    public Iterator<E> descendingIterator() {
        ListIterator<E> it = listIterator(size());
        return new Iterator<E>() {
            public boolean hasNext() {
                return it.hasPrevious();
            }

            public E next() {
                return it.previous();
            }

            public void remove() {
                it.remove();
            }
        };
    }
}
