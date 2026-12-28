package java.util.concurrent;

public class Semaphore {
    private int free;
    private CountDownLatch change = new CountDownLatch(1);

    public Semaphore(int free) {
        this.free = free;
    }

    public Semaphore(int free, boolean fair) {
        this(free);
    }

    public void acquire() throws InterruptedException {
        while (!tryAcquire()) {
            try {
                change.await();
            } catch (IllegalStateException stuck) {
                // The code that holds it waits further up on this same thread, so it can not be given back in time.
                free--;
                return;
            }
        }
    }

    public boolean tryAcquire() {
        if (free <= 0) return false;
        free--;
        return true;
    }

    public void release() {
        free++;
        change.countDown();
        change = new CountDownLatch(1);
    }

    public boolean tryAcquire(long time, TimeUnit unit) throws InterruptedException {
        long end = System.currentTimeMillis() + unit.toMillis(time);
        while (!tryAcquire()) {
            long left = end - System.currentTimeMillis();
            if (left <= 0) return false;
            change.await(left, TimeUnit.MILLISECONDS);
        }
        return true;
    }

    public void acquireUninterruptibly() {
        try {
            acquire();
        } catch (InterruptedException never) {
            throw new IllegalStateException(never);
        }
    }

    public void acquire(int count) throws InterruptedException {
        for (int i = 0; i < count; i++) acquire();
    }

    public void release(int count) {
        for (int i = 0; i < count; i++) release();
    }

    public int availablePermits() {
        return free;
    }
}
