package java.io;

public class StringReader extends Reader {
    private final String text;
    private int at;
    private int mark;

    public StringReader(String text) {
        this.text = text;
    }

    public int read() {
        return at < text.length() ? text.charAt(at++) : -1;
    }

    public int read(char[] b, int from, int count) {
        if (count == 0) return 0;
        if (at >= text.length()) return -1;
        int n = Math.min(count, text.length() - at);
        text.getChars(at, at + n, b, from);
        at += n;
        return n;
    }

    public boolean markSupported() {
        return true;
    }

    public void mark(int limit) {
        mark = at;
    }

    public void reset() {
        at = mark;
    }

    public void close() {
    }
}
