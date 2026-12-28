package java.io;

public abstract class OutputStream implements Closeable, Flushable {
    public OutputStream() {
    }

    public abstract void write(int b) throws IOException;

    public void write(byte[] b) throws IOException {
        write(b, 0, b.length);
    }

    public void write(byte[] b, int from, int count) throws IOException {
        for (int i = 0; i < count; i++) write(b[from + i]);
    }

    public void flush() throws IOException {
    }

    public void close() throws IOException {
    }
}
