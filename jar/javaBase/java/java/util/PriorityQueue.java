package java.util;

public class PriorityQueue<E> extends AbstractCollection<E> implements Queue<E> {
    private final ArrayList<E> items = new ArrayList<>();
    private final Comparator<? super E> order;

    public PriorityQueue() {
        this(null);
    }

    public PriorityQueue(int capacity, Comparator<? super E> order) {
        this(order);
    }

    public PriorityQueue(Comparator<? super E> order) {
        this.order = order;
    }

    public boolean add(E e) {
        int at = Collections.binarySearch(items, e, order);
        at = at < 0 ? -at - 1 : at;
        while (at < items.size() && Collections.compare(items.get(at), e, order) == 0) at++;
        items.add(at, e);
        return true;
    }

    public boolean offer(E e) {
        return add(e);
    }

    public E poll() {
        return items.isEmpty() ? null : items.remove(0);
    }

    public E remove() {
        if (items.isEmpty()) throw new NoSuchElementException();
        return items.remove(0);
    }

    public E peek() {
        return items.isEmpty() ? null : items.get(0);
    }

    public E element() {
        if (items.isEmpty()) throw new NoSuchElementException();
        return items.get(0);
    }

    public int size() {
        return items.size();
    }

    public Iterator<E> iterator() {
        return items.iterator();
    }
}
