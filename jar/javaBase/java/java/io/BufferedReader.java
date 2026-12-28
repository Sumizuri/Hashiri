package java.io;

public class BufferedReader extends Reader {
    private final Reader in;
    private int kept = -2;

    public BufferedReader(Reader in) {
        this.in = in;
    }

    public BufferedReader(Reader in, int size) {
        this(in);
    }

    public int read() throws IOException {
        if (kept == -2) return in.read();
        int c = kept;
        kept = -2;
        return c;
    }

    public int read(char[] b, int from, int count) throws IOException {
        if (kept == -2) return in.read(b, from, count);
        int c = read();
        if (c < 0) return -1;
        b[from] = (char) c;
        return 1;
    }

    public String readLine() throws IOException {
        StringBuilder out = new StringBuilder();
        int c = read();
        if (c < 0) return null;
        while (c >= 0 && c != '\n' && c != '\r') {
            out.append((char) c);
            c = read();
        }
        if (c == '\r') {
            kept = in.read();
            if (kept == '\n') kept = -2;
        }
        return out.toString();
    }

    public void close() throws IOException {
        in.close();
    }
}
