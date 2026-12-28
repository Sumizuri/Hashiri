package java.util.concurrent;

import java.util.Collection;

public class ArrayBlockingQueue<E> extends LinkedBlockingDeque<E> {
    public ArrayBlockingQueue() {
    }

    public ArrayBlockingQueue(int most) {
        super(most);
    }

    public ArrayBlockingQueue(Collection<? extends E> all) {
        super(all);
    }
}
