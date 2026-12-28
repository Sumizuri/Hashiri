package java.util;

public class StringTokenizer implements Enumeration<Object> {
    private final String text;
    private String marks;
    private final boolean keep;
    private int at;

    public StringTokenizer(String text, String marks, boolean keep) {
        this.text = text;
        this.marks = marks;
        this.keep = keep;
    }

    public StringTokenizer(String text, String marks) {
        this(text, marks, false);
    }

    public StringTokenizer(String text) {
        this(text, " \t\n\r\f", false);
    }

    private int start(int from) {
        while (!keep && from < text.length() && marks.indexOf(text.charAt(from)) >= 0) from++;
        return from;
    }

    private int end(int from) {
        int to = from;
        while (to < text.length() && marks.indexOf(text.charAt(to)) < 0) to++;
        return keep && to == from && to < text.length() ? to + 1 : to;
    }

    public boolean hasMoreTokens() {
        return start(at) < text.length();
    }

    public String nextToken() {
        int from = start(at);
        if (from >= text.length()) throw new NoSuchElementException();
        at = end(from);
        return text.substring(from, at);
    }

    public String nextToken(String marks) {
        this.marks = marks;
        return nextToken();
    }

    public boolean hasMoreElements() {
        return hasMoreTokens();
    }

    public Object nextElement() {
        return nextToken();
    }

    public int countTokens() {
        int count = 0;
        for (int from = start(at); from < text.length(); from = start(end(from))) count++;
        return count;
    }
}
