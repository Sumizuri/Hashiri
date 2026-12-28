package java.io;

public abstract class Reader implements Closeable {
    protected Object lock;

    protected Reader() {
    }

    protected Reader(Object lock) {
        this.lock = lock;
    }

    public int read() throws IOException {
        char[] one = new char[1];
        return read(one, 0, 1) < 0 ? -1 : one[0];
    }

    public int read(char[] b) throws IOException {
        return read(b, 0, b.length);
    }

    public abstract int read(char[] b, int from, int count) throws IOException;

    public long skip(long n) throws IOException {
        long done = 0;
        while (done < n && read() >= 0) done++;
        return done;
    }

    public boolean ready() throws IOException {
        return true;
    }

    public boolean markSupported() {
        return false;
    }

    public void mark(int limit) throws IOException {
        throw new IOException("mark() not supported");
    }

    public void reset() throws IOException {
        throw new IOException("reset() not supported");
    }

    public abstract void close() throws IOException;
}
