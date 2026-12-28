package java.util.concurrent;

import java.util.Collection;
import java.util.List;

public interface ExecutorService extends Executor, AutoCloseable {
    void shutdown();

    List<Runnable> shutdownNow();

    boolean isShutdown();

    boolean isTerminated();

    boolean awaitTermination(long time, TimeUnit unit) throws InterruptedException;

    <T> Future<T> submit(Callable<T> work);

    <T> Future<T> submit(Runnable work, T value);

    Future<?> submit(Runnable work);

    <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> all) throws InterruptedException;

    <T> T invokeAny(Collection<? extends Callable<T>> all) throws InterruptedException, ExecutionException;

    default void close() {
        shutdown();
    }
}
