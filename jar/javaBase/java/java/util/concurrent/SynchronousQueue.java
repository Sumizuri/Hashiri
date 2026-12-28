package java.util.concurrent;

public class SynchronousQueue<E> extends LinkedBlockingDeque<E> {
    public SynchronousQueue() {
        super(1);
    }

    public SynchronousQueue(boolean fair) {
        super(1);
    }
}
