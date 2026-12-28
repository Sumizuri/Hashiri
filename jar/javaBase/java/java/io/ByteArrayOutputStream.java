package java.io;

import java.util.Arrays;

public class ByteArrayOutputStream extends OutputStream {
    protected byte[] buf;
    protected int count;

    public ByteArrayOutputStream() {
        this(32);
    }

    public ByteArrayOutputStream(int size) {
        buf = new byte[size];
    }

    private void room(int more) {
        if (count + more > buf.length) buf = Arrays.copyOf(buf, Math.max(buf.length * 2, count + more));
    }

    public void write(int b) {
        room(1);
        buf[count++] = (byte) b;
    }

    public void write(byte[] b, int from, int length) {
        room(length);
        System.arraycopy(b, from, buf, count, length);
        count += length;
    }

    public void reset() {
        count = 0;
    }

    public int size() {
        return count;
    }

    public byte[] toByteArray() {
        return Arrays.copyOf(buf, count);
    }

    public String toString() {
        return new String(buf, 0, count);
    }

    public String toString(String charset) throws UnsupportedEncodingException {
        return new String(toByteArray(), charset);
    }
}
