package java.io;

public abstract class InputStream implements Closeable {
    public InputStream() {
    }

    public abstract int read() throws IOException;

    public int read(byte[] b) throws IOException {
        return read(b, 0, b.length);
    }

    public int read(byte[] b, int from, int count) throws IOException {
        for (int i = 0; i < count; i++) {
            int c = read();
            if (c < 0) return i == 0 ? -1 : i;
            b[from + i] = (byte) c;
        }
        return count;
    }

    public byte[] readAllBytes() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] piece = new byte[8192];
        for (int n; (n = read(piece, 0, piece.length)) >= 0;) out.write(piece, 0, n);
        return out.toByteArray();
    }

    public long skip(long n) throws IOException {
        long done = 0;
        while (done < n && read() >= 0) done++;
        return done;
    }

    public int available() throws IOException {
        return 0;
    }

    public void close() throws IOException {
    }

    public void mark(int limit) {
    }

    public void reset() throws IOException {
        throw new IOException("mark/reset not supported");
    }

    public boolean markSupported() {
        return false;
    }

    public byte[] readNBytes(int count) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] piece = new byte[Math.min(count, 8192)];
        while (out.size() < count) {
            int n = read(piece, 0, Math.min(piece.length, count - out.size()));
            if (n < 0) break;
            out.write(piece, 0, n);
        }
        return out.toByteArray();
    }

    public long transferTo(OutputStream to) throws IOException {
        byte[] all = readAllBytes();
        to.write(all);
        return all.length;
    }
}
