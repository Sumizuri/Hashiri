package java.util.concurrent.locks;

import java.util.ArrayDeque;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

// Code that waits lets other work run until it is called or its time is over.
final class Turn implements Condition {
    private final ArrayDeque<CountDownLatch> waiting = new ArrayDeque<>();

    private CountDownLatch enter() {
        CountDownLatch own = new CountDownLatch(1);
        waiting.addLast(own);
        return own;
    }

    public void await() throws InterruptedException {
        enter().await();
    }

    public void awaitUninterruptibly() {
        try {
            await();
        } catch (InterruptedException never) {
            throw new IllegalStateException(never);
        }
    }

    public long awaitNanos(long nanos) throws InterruptedException {
        long end = System.nanoTime() + nanos;
        await(nanos, TimeUnit.NANOSECONDS);
        return end - System.nanoTime();
    }

    public boolean await(long time, TimeUnit unit) throws InterruptedException {
        CountDownLatch own = enter();
        long millis = (unit.toNanos(time) + 999999) / 1000000;
        boolean called = own.await(Math.max(0, millis), TimeUnit.MILLISECONDS);
        waiting.remove(own);
        return called;
    }

    public void signal() {
        CountDownLatch next = waiting.pollFirst();
        if (next != null) next.countDown();
    }

    public void signalAll() {
        while (!waiting.isEmpty()) signal();
    }
}
