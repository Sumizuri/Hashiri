package java.io;

public abstract class Writer implements Appendable, Closeable, Flushable {
    protected Writer() {
    }

    public void write(int c) throws IOException {
        write(new char[] {(char) c}, 0, 1);
    }

    public void write(char[] b) throws IOException {
        write(b, 0, b.length);
    }

    public abstract void write(char[] b, int from, int count) throws IOException;

    public void write(String s) throws IOException {
        write(s, 0, s.length());
    }

    public void write(String s, int from, int count) throws IOException {
        write(s.substring(from, from + count).toCharArray(), 0, count);
    }

    public Writer append(CharSequence s) throws IOException {
        write(String.valueOf(s));
        return this;
    }

    public Writer append(CharSequence s, int from, int to) throws IOException {
        return append(String.valueOf(s).substring(from, to));
    }

    public Writer append(char c) throws IOException {
        write(c);
        return this;
    }

    public abstract void flush() throws IOException;

    public abstract void close() throws IOException;
}
