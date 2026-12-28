package java.util.concurrent.locks;

public interface Lock {
    void lock();

    void unlock();

    boolean tryLock();

    boolean tryLock(long time, java.util.concurrent.TimeUnit unit) throws InterruptedException;

    void lockInterruptibly() throws InterruptedException;

    Condition newCondition();
}
