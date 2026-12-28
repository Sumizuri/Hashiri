package java.util.concurrent.locks;

// There is only one thread here, so a lock is always free.
public class ReentrantLock implements Lock {
    public ReentrantLock() {
    }

    public ReentrantLock(boolean fair) {
    }

    public void lock() {
    }

    public void unlock() {
    }

    public boolean tryLock() {
        return true;
    }

    public Condition newCondition() {
        return new Turn();
    }

    public boolean tryLock(long time, java.util.concurrent.TimeUnit unit) {
        return true;
    }

    public void lockInterruptibly() {
    }

    public boolean isLocked() {
        return false;
    }

    public int getHoldCount() {
        return 1;
    }

    public boolean isHeldByCurrentThread() {
        return true;
    }
}
