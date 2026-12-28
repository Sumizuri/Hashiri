package java.io;

public class StringWriter extends Writer {
    private final StringBuffer text = new StringBuffer();

    public StringWriter() {
    }

    public void write(char[] b, int from, int count) {
        text.append(b, from, count);
    }

    public void write(String s) {
        text.append(s);
    }

    public StringBuffer getBuffer() {
        return text;
    }

    public String toString() {
        return text.toString();
    }

    public void flush() {
    }

    public void close() {
    }
}
