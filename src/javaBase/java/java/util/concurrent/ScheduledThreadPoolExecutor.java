package java.util.concurrent;

public class ScheduledThreadPoolExecutor extends ThreadPoolExecutor implements ScheduledExecutorService {
    // Runs the work when the time has come, while other code waits.
    private static native void later(long millis, Runnable work);

    public ScheduledThreadPoolExecutor(int core) {
        super(core, core, 0, TimeUnit.SECONDS, new LinkedBlockingQueue<>());
    }

    public ScheduledThreadPoolExecutor(int core, ThreadFactory factory) {
        super(core, core, 0, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), factory);
    }

    private static final class Timed<V> extends FutureTask<V> implements ScheduledFuture<V> {
        private long at;

        Timed(Callable<V> work, long at) {
            super(work);
            this.at = at;
        }

        public long getDelay(TimeUnit unit) {
            return unit.convert(at - System.currentTimeMillis(), TimeUnit.MILLISECONDS);
        }

        public int compareTo(Delayed o) {
            return Long.compare(getDelay(TimeUnit.MILLISECONDS), o.getDelay(TimeUnit.MILLISECONDS));
        }
    }

    public <V> ScheduledFuture<V> schedule(Callable<V> work, long time, TimeUnit unit) {
        long millis = Math.max(0, unit.toMillis(time));
        Timed<V> task = new Timed<>(work, System.currentTimeMillis() + millis);
        later(millis, () -> {
            if (!task.isCancelled()) task.run();
        });
        return task;
    }

    public ScheduledFuture<?> schedule(Runnable work, long time, TimeUnit unit) {
        return schedule(() -> {
            work.run();
            return null;
        }, time, unit);
    }

    public ScheduledFuture<?> scheduleAtFixedRate(Runnable work, long first, long every, TimeUnit unit) {
        Timed<Object> all = new Timed<>(() -> null, System.currentTimeMillis() + unit.toMillis(first));
        again(all, work, unit.toMillis(first), unit.toMillis(every));
        return all;
    }

    private void again(Timed<Object> all, Runnable work, long wait, long every) {
        later(wait, () -> {
            if (all.isCancelled() || isShutdown()) return;
            work.run();
            all.at = System.currentTimeMillis() + every;
            again(all, work, every, every);
        });
    }

    public ScheduledFuture<?> scheduleWithFixedDelay(Runnable work, long first, long every, TimeUnit unit) {
        return scheduleAtFixedRate(work, first, every, unit);
    }

    public void setRemoveOnCancelPolicy(boolean remove) {
    }
}
