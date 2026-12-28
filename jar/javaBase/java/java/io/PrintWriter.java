package java.io;

public class PrintWriter extends Writer {
    private final Writer out;

    public PrintWriter(Writer out) {
        this.out = out;
    }

    public PrintWriter(Writer out, boolean flush) {
        this.out = out;
    }

    public void write(char[] b, int from, int count) {
        print(new String(b, from, count));
    }

    public void print(String text) {
        try {
            out.write(String.valueOf(text));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public void println(String text) {
        print(text + "\n");
    }

    public void println(Object o) {
        print(o + "\n");
    }

    public void flush() {
    }

    public void close() {
    }
}
