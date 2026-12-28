package java.util.zip;

import java.io.ByteArrayOutputStream;

// Packs bytes in plain blocks, which every reader opens. The result is right but not smaller.
public class Deflater {
    public static final int DEFLATED = 8;
    public static final int BEST_SPEED = 1;
    public static final int BEST_COMPRESSION = 9;
    public static final int DEFAULT_COMPRESSION = -1;
    private final boolean raw;
    private final ByteArrayOutputStream in = new ByteArrayOutputStream();
    private byte[] out;
    private int at;
    private boolean last;

    public Deflater() {
        this(DEFAULT_COMPRESSION, false);
    }

    public Deflater(int level) {
        this(level, false);
    }

    public Deflater(int level, boolean raw) {
        this.raw = raw;
    }

    public void setInput(byte[] b) {
        setInput(b, 0, b.length);
    }

    public void setInput(byte[] b, int from, int count) {
        in.write(b, from, count);
    }

    public void setLevel(int level) {
    }

    public void finish() {
        last = true;
    }

    public boolean finished() {
        return out != null && at >= out.length;
    }

    public boolean needsInput() {
        return !last;
    }

    static byte[] pack(byte[] all, boolean raw) {
        ByteArrayOutputStream to = new ByteArrayOutputStream(all.length + 32);
        if (!raw) {
            to.write(0x78);
            to.write(0x9c);
        }
        int from = 0;
        do {
            int count = Math.min(65535, all.length - from);
            to.write(from + count == all.length ? 1 : 0);
            to.write(count);
            to.write(count >> 8);
            to.write(~count);
            to.write(~count >> 8);
            to.write(all, from, count);
            from += count;
        } while (from < all.length);
        if (!raw) {
            int a = 1;
            int b = 0;
            for (byte each : all) {
                a = (a + (each & 255)) % 65521;
                b = (b + a) % 65521;
            }
            for (int sum : new int[] {b, a}) {
                to.write(sum >> 8);
                to.write(sum);
            }
        }
        return to.toByteArray();
    }

    public int deflate(byte[] b) {
        return deflate(b, 0, b.length);
    }

    public int deflate(byte[] b, int from, int count) {
        if (!last) return 0;
        if (out == null) out = pack(in.toByteArray(), raw);
        int n = Math.min(count, out.length - at);
        System.arraycopy(out, at, b, from, n);
        at += n;
        return n;
    }

    public void reset() {
        in.reset();
        out = null;
        at = 0;
        last = false;
    }

    public void end() {
    }
}
