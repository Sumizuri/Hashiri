package java.util.concurrent;

public class FutureTask<V> implements RunnableFuture<V> {
    private final Callable<V> work;
    private final CountDownLatch done = new CountDownLatch(1);
    private V value;
    private Throwable failure;
    private boolean cancelled;

    public FutureTask(Callable<V> work) {
        this.work = work;
    }

    public FutureTask(Runnable work, V value) {
        this(() -> {
            work.run();
            return value;
        });
    }

    public void run() {
        if (isDone()) return;
        try {
            value = work.call();
        } catch (Throwable error) {
            failure = error;
        }
        if (!isDone()) done.countDown();
        done();
    }

    protected void done() {
    }

    public boolean cancel(boolean stop) {
        if (isDone()) return false;
        cancelled = true;
        done.countDown();
        done();
        return true;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public boolean isDone() {
        return done.getCount() == 0;
    }

    private V answer() throws ExecutionException {
        if (cancelled) throw new CancellationException();
        if (failure != null) throw new ExecutionException(failure);
        return value;
    }

    public V get() throws InterruptedException, ExecutionException {
        done.await();
        return answer();
    }

    public V get(long time, TimeUnit unit) throws InterruptedException, ExecutionException, TimeoutException {
        if (!done.await(time, unit)) throw new TimeoutException();
        return answer();
    }
}
