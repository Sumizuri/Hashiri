package java.util.concurrent;

import java.util.Collection;
import java.util.Comparator;
import java.util.PriorityQueue;

public class PriorityBlockingQueue<E> extends PriorityQueue<E> implements BlockingQueue<E> {
    private final Object change = new Object();

    public PriorityBlockingQueue() {
    }

    public PriorityBlockingQueue(int size) {
    }

    public PriorityBlockingQueue(int size, Comparator<? super E> order) {
        super(size, order);
    }

    public PriorityBlockingQueue(Collection<? extends E> from) {
        addAll(from);
    }

    public boolean add(E e) {
        super.add(e);
        synchronized (change) {
            change.notifyAll();
        }
        return true;
    }

    public void put(E e) {
        add(e);
    }

    public boolean offer(E e, long time, TimeUnit unit) {
        return add(e);
    }

    public E take() throws InterruptedException {
        synchronized (change) {
            while (isEmpty()) change.wait();
        }
        return poll();
    }

    public E poll(long time, TimeUnit unit) throws InterruptedException {
        long end = System.currentTimeMillis() + unit.toMillis(time);
        synchronized (change) {
            for (long left; isEmpty() && (left = end - System.currentTimeMillis()) > 0;) change.wait(left);
        }
        return poll();
    }

    public int remainingCapacity() {
        return Integer.MAX_VALUE;
    }

    public int drainTo(Collection<? super E> to) {
        return drainTo(to, Integer.MAX_VALUE);
    }

    public int drainTo(Collection<? super E> to, int most) {
        int count = 0;
        for (; count < most && !isEmpty(); count++) to.add(poll());
        return count;
    }
}
