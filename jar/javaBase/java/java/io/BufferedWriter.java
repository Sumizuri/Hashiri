package java.io;

public class BufferedWriter extends Writer {
    private final Writer out;

    public BufferedWriter(Writer out) {
        this.out = out;
    }

    public BufferedWriter(Writer out, int size) {
        this.out = out;
    }

    public void write(char[] b, int from, int count) throws IOException {
        out.write(b, from, count);
    }

    public void newLine() throws IOException {
        out.write("\n");
    }

    public void flush() throws IOException {
        out.flush();
    }

    public void close() throws IOException {
        out.close();
    }
}
