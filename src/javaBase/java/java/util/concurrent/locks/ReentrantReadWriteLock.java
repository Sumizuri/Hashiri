package java.util.concurrent.locks;

public class ReentrantReadWriteLock implements ReadWriteLock {
    private final ReadLock read = new ReadLock();
    private final WriteLock write = new WriteLock();

    public ReentrantReadWriteLock() {
    }

    public ReentrantReadWriteLock(boolean fair) {
    }

    public ReadLock readLock() {
        return read;
    }

    public WriteLock writeLock() {
        return write;
    }

    public int getReadHoldCount() {
        return 0;
    }

    public int getWriteHoldCount() {
        return 0;
    }

    public static class ReadLock extends ReentrantLock {
    }

    public static class WriteLock extends ReentrantLock {
    }
}
