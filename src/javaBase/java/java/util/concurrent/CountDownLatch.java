package java.util.concurrent;

public class CountDownLatch {
    private static native void pump(CountDownLatch latch, long millis);

    private long count;

    public CountDownLatch(int count) {
        this.count = count;
    }

    public long getCount() {
        return count;
    }

    public void countDown() {
        if (count > 0) count--;
    }

    public void await() throws InterruptedException {
        pump(this, -1);
    }

    public boolean await(long time, TimeUnit unit) throws InterruptedException {
        pump(this, unit.toMillis(time));
        return count == 0;
    }
}
