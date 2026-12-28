package java.util.concurrent;

public interface ScheduledExecutorService extends ExecutorService {
    ScheduledFuture<?> schedule(Runnable work, long time, TimeUnit unit);

    <V> ScheduledFuture<V> schedule(Callable<V> work, long time, TimeUnit unit);

    ScheduledFuture<?> scheduleAtFixedRate(Runnable work, long first, long every, TimeUnit unit);

    ScheduledFuture<?> scheduleWithFixedDelay(Runnable work, long first, long every, TimeUnit unit);
}
