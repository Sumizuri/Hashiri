package java.util.concurrent;

import java.util.ArrayDeque;
import java.util.Collection;

public class LinkedBlockingDeque<E> extends ArrayDeque<E> implements BlockingQueue<E> {
    private final int most;
    // Counted down each time something is put in or taken out.
    private CountDownLatch change = new CountDownLatch(1);

    public LinkedBlockingDeque() {
        this(Integer.MAX_VALUE);
    }

    public LinkedBlockingDeque(int most) {
        this.most = most;
    }

    public LinkedBlockingDeque(Collection<? extends E> all) {
        this();
        addAll(all);
    }

    private void changed() {
        change.countDown();
        change = new CountDownLatch(1);
    }

    public boolean offerLast(E e) {
        if (size() >= most) return false;
        super.addLast(e);
        changed();
        return true;
    }

    public void addLast(E e) {
        if (!offerLast(e)) throw new IllegalStateException("Queue full");
    }

    public boolean add(E e) {
        addLast(e);
        return true;
    }

    public boolean offer(E e) {
        return offerLast(e);
    }

    public void put(E e) throws InterruptedException {
        while (!offerLast(e)) change.await();
    }

    public boolean offer(E e, long time, TimeUnit unit) throws InterruptedException {
        long end = System.currentTimeMillis() + unit.toMillis(time);
        while (!offerLast(e)) {
            long left = end - System.currentTimeMillis();
            if (left <= 0) return false;
            change.await(left, TimeUnit.MILLISECONDS);
        }
        return true;
    }

    public E pollFirst() {
        E out = super.pollFirst();
        if (out != null) changed();
        return out;
    }

    public E poll() {
        return pollFirst();
    }

    public E take() throws InterruptedException {
        while (isEmpty()) change.await();
        return pollFirst();
    }

    public E poll(long time, TimeUnit unit) throws InterruptedException {
        long end = System.currentTimeMillis() + unit.toMillis(time);
        while (isEmpty()) {
            long left = end - System.currentTimeMillis();
            if (left <= 0) return null;
            change.await(left, TimeUnit.MILLISECONDS);
        }
        return pollFirst();
    }

    public int remainingCapacity() {
        return most - size();
    }

    public int drainTo(Collection<? super E> to) {
        return drainTo(to, Integer.MAX_VALUE);
    }

    public int drainTo(Collection<? super E> to, int count) {
        int n = 0;
        while (n < count && !isEmpty()) {
            to.add(pollFirst());
            n++;
        }
        return n;
    }
}
