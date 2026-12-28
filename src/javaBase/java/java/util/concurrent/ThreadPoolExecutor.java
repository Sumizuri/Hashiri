package java.util.concurrent;

import java.util.ArrayList;
import java.util.List;

// There is one thread, so work waits in line and runs as soon as the code before it waits for something.
public class ThreadPoolExecutor extends AbstractExecutorService {
    private final ArrayList<Runnable> waiting = new ArrayList<>();
    private final BlockingQueue<Runnable> queue;
    private ThreadFactory factory;
    private RejectedExecutionHandler refused;
    private int core;
    private int most;
    private long keepAlive;
    private int busy;
    private long finished;
    private boolean closed;
    private final CountDownLatch over = new CountDownLatch(1);

    public ThreadPoolExecutor(int core, int most, long time, TimeUnit unit, BlockingQueue<Runnable> queue) {
        this(core, most, time, unit, queue, Executors.defaultThreadFactory(), null);
    }

    public ThreadPoolExecutor(int core, int most, long time, TimeUnit unit, BlockingQueue<Runnable> queue, ThreadFactory factory) {
        this(core, most, time, unit, queue, factory, null);
    }

    public ThreadPoolExecutor(int core, int most, long time, TimeUnit unit, BlockingQueue<Runnable> queue, RejectedExecutionHandler refused) {
        this(core, most, time, unit, queue, Executors.defaultThreadFactory(), refused);
    }

    public ThreadPoolExecutor(int core, int most, long time, TimeUnit unit, BlockingQueue<Runnable> queue, ThreadFactory factory, RejectedExecutionHandler refused) {
        this.core = core;
        this.most = most;
        this.keepAlive = unit.toMillis(time);
        this.queue = queue;
        this.factory = factory;
        this.refused = refused;
    }

    public void execute(Runnable work) {
        if (work == null) throw new NullPointerException();
        if (closed) {
            if (refused == null) throw new RejectedExecutionException("Task " + work + " rejected from a closed executor");
            refused.rejectedExecution(work, this);
            return;
        }
        waiting.add(work);
        factory.newThread(this::next).start();
    }

    private void next() {
        if (waiting.isEmpty()) return;
        Runnable work = waiting.remove(0);
        busy++;
        Throwable failure = null;
        beforeExecute(Thread.currentThread(), work);
        try {
            work.run();
        } catch (Throwable error) {
            failure = error;
        }
        busy--;
        finished++;
        afterExecute(work, failure);
        end();
        if (failure instanceof RuntimeException) throw (RuntimeException) failure;
        if (failure instanceof Error) throw (Error) failure;
    }

    private void end() {
        if (!closed || busy > 0 || !waiting.isEmpty() || over.getCount() == 0) return;
        over.countDown();
        terminated();
    }

    protected void beforeExecute(Thread on, Runnable work) {
    }

    protected void afterExecute(Runnable work, Throwable failure) {
    }

    protected void terminated() {
    }

    public void shutdown() {
        closed = true;
        end();
    }

    public List<Runnable> shutdownNow() {
        ArrayList<Runnable> left = new ArrayList<>(waiting);
        waiting.clear();
        shutdown();
        return left;
    }

    public boolean isShutdown() {
        return closed;
    }

    public boolean isTerminated() {
        return over.getCount() == 0;
    }

    public boolean awaitTermination(long time, TimeUnit unit) throws InterruptedException {
        return over.await(time, unit);
    }

    public BlockingQueue<Runnable> getQueue() {
        return queue;
    }

    public void allowCoreThreadTimeOut(boolean allow) {
    }

    public int prestartAllCoreThreads() {
        return core;
    }

    public boolean remove(Runnable work) {
        return waiting.remove(work);
    }

    public void setCorePoolSize(int size) {
        core = size;
    }

    public int getCorePoolSize() {
        return core;
    }

    public void setMaximumPoolSize(int size) {
        most = size;
    }

    public int getMaximumPoolSize() {
        return most;
    }

    public void setKeepAliveTime(long time, TimeUnit unit) {
        keepAlive = unit.toMillis(time);
    }

    public long getKeepAliveTime(TimeUnit unit) {
        return unit.convert(keepAlive, TimeUnit.MILLISECONDS);
    }

    public void setThreadFactory(ThreadFactory factory) {
        this.factory = factory;
    }

    public ThreadFactory getThreadFactory() {
        return factory;
    }

    public void setRejectedExecutionHandler(RejectedExecutionHandler refused) {
        this.refused = refused;
    }

    public int getActiveCount() {
        return busy;
    }

    public int getPoolSize() {
        return busy;
    }

    public long getCompletedTaskCount() {
        return finished;
    }

    public long getTaskCount() {
        return finished + busy + waiting.size();
    }

    public static class AbortPolicy implements RejectedExecutionHandler {
        public void rejectedExecution(Runnable work, ThreadPoolExecutor by) {
            throw new RejectedExecutionException("Task " + work + " rejected");
        }
    }

    public static class DiscardPolicy implements RejectedExecutionHandler {
        public void rejectedExecution(Runnable work, ThreadPoolExecutor by) {
        }
    }

    public static class DiscardOldestPolicy extends DiscardPolicy {
    }

    public static class CallerRunsPolicy implements RejectedExecutionHandler {
        public void rejectedExecution(Runnable work, ThreadPoolExecutor by) {
            if (!by.isShutdown()) work.run();
        }
    }
}
