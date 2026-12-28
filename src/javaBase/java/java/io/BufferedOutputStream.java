package java.io;

public class BufferedOutputStream extends OutputStream {
    private final OutputStream out;

    public BufferedOutputStream(OutputStream out) {
        this.out = out;
    }

    public BufferedOutputStream(OutputStream out, int size) {
        this.out = out;
    }

    public void write(int b) throws IOException {
        out.write(b);
    }

    public void write(byte[] b, int from, int count) throws IOException {
        out.write(b, from, count);
    }

    public void flush() throws IOException {
        out.flush();
    }

    public void close() throws IOException {
        out.close();
    }
}
