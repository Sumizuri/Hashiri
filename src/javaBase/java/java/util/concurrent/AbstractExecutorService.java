package java.util.concurrent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public abstract class AbstractExecutorService implements ExecutorService {
    protected <T> RunnableFuture<T> newTaskFor(Callable<T> work) {
        return new FutureTask<>(work);
    }

    protected <T> RunnableFuture<T> newTaskFor(Runnable work, T value) {
        return new FutureTask<>(work, value);
    }

    public <T> Future<T> submit(Callable<T> work) {
        RunnableFuture<T> task = newTaskFor(work);
        execute(task);
        return task;
    }

    public <T> Future<T> submit(Runnable work, T value) {
        RunnableFuture<T> task = newTaskFor(work, value);
        execute(task);
        return task;
    }

    public Future<?> submit(Runnable work) {
        return submit(work, null);
    }

    public <T> List<Future<T>> invokeAll(Collection<? extends Callable<T>> all) throws InterruptedException {
        ArrayList<Future<T>> out = new ArrayList<>();
        for (Callable<T> each : all) out.add(submit(each));
        for (Future<T> each : out) {
            try {
                each.get();
            } catch (ExecutionException | CancellationException told) {
                continue;
            }
        }
        return out;
    }

    public <T> T invokeAny(Collection<? extends Callable<T>> all) throws InterruptedException, ExecutionException {
        ExecutionException last = null;
        for (Callable<T> each : all) {
            try {
                return submit(each).get();
            } catch (ExecutionException failed) {
                last = failed;
            }
        }
        if (last == null) throw new IllegalArgumentException();
        throw last;
    }
}
