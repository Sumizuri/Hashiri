package java.util.concurrent;

public class Executors {
    private Executors() {
    }

    public static ThreadFactory defaultThreadFactory() {
        return Thread::new;
    }

    private static ThreadPoolExecutor pool(int size, ThreadFactory factory) {
        return new ThreadPoolExecutor(size, size, 0, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), factory);
    }

    public static ExecutorService newFixedThreadPool(int size) {
        return pool(size, defaultThreadFactory());
    }

    public static ExecutorService newFixedThreadPool(int size, ThreadFactory factory) {
        return pool(size, factory);
    }

    public static ExecutorService newWorkStealingPool() {
        return newFixedThreadPool(1);
    }

    public static ExecutorService newSingleThreadExecutor() {
        return newFixedThreadPool(1);
    }

    public static ExecutorService newSingleThreadExecutor(ThreadFactory factory) {
        return pool(1, factory);
    }

    public static ExecutorService newCachedThreadPool() {
        return newFixedThreadPool(1);
    }

    public static ExecutorService newCachedThreadPool(ThreadFactory factory) {
        return pool(1, factory);
    }

    public static ScheduledExecutorService newScheduledThreadPool(int size) {
        return new ScheduledThreadPoolExecutor(size);
    }

    public static ScheduledExecutorService newScheduledThreadPool(int size, ThreadFactory factory) {
        return new ScheduledThreadPoolExecutor(size, factory);
    }

    public static ScheduledExecutorService newSingleThreadScheduledExecutor() {
        return new ScheduledThreadPoolExecutor(1);
    }

    public static ScheduledExecutorService newSingleThreadScheduledExecutor(ThreadFactory factory) {
        return new ScheduledThreadPoolExecutor(1, factory);
    }

    public static Callable<Object> callable(Runnable work) {
        return () -> {
            work.run();
            return null;
        };
    }
}
