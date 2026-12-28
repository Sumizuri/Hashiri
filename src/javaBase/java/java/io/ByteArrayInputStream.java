package java.io;

public class ByteArrayInputStream extends InputStream {
    protected byte[] buf;
    protected int pos;
    protected int mark;
    protected int count;

    public ByteArrayInputStream(byte[] b) {
        this(b, 0, b.length);
    }

    public ByteArrayInputStream(byte[] b, int from, int length) {
        buf = b;
        pos = from;
        mark = from;
        count = Math.min(from + length, b.length);
    }

    public int read() {
        return pos < count ? buf[pos++] & 255 : -1;
    }

    public int read(byte[] b, int from, int length) {
        if (length == 0) return 0;
        if (pos >= count) return -1;
        int n = Math.min(length, count - pos);
        System.arraycopy(buf, pos, b, from, n);
        pos += n;
        return n;
    }

    public long skip(long n) {
        long k = Math.max(0, Math.min(n, count - pos));
        pos += (int) k;
        return k;
    }

    public int available() {
        return count - pos;
    }

    public boolean markSupported() {
        return true;
    }

    public void mark(int limit) {
        mark = pos;
    }

    public void reset() {
        pos = mark;
    }
}
