package java.util.zip;

// The system unpacks everything at once, and what was asked for is handed out in pieces.
public class Inflater {
    private final boolean raw;
    private byte[] in = new byte[0];
    private byte[] out;
    private int at;

    public Inflater() {
        this(false);
    }

    public Inflater(boolean raw) {
        this.raw = raw;
    }

    private static native byte[] unpack(byte[] bytes, boolean raw);

    public void setInput(byte[] b) {
        setInput(b, 0, b.length);
    }

    public void setInput(byte[] b, int from, int count) {
        byte[] more = new byte[in.length + count];
        System.arraycopy(in, 0, more, 0, in.length);
        System.arraycopy(b, from, more, in.length, count);
        in = more;
    }

    public int inflate(byte[] b) throws DataFormatException {
        return inflate(b, 0, b.length);
    }

    public int inflate(byte[] b, int from, int count) throws DataFormatException {
        if (out == null) {
            out = unpack(in, raw);
            if (out == null) return 0;
        }
        int n = Math.min(count, out.length - at);
        System.arraycopy(out, at, b, from, n);
        at += n;
        return n;
    }

    // Everything that comes out, in one piece.
    byte[] all() throws ZipException {
        byte[] done = unpack(in, raw);
        if (done == null) throw new ZipException("damaged data");
        return done;
    }

    public long getBytesWritten() {
        return at;
    }

    public boolean finished() {
        return out != null && at >= out.length;
    }

    public boolean needsInput() {
        return out == null;
    }

    public boolean needsDictionary() {
        return false;
    }

    public int getRemaining() {
        return 0;
    }

    public void reset() {
        in = new byte[0];
        out = null;
        at = 0;
    }

    public void end() {
    }
}
