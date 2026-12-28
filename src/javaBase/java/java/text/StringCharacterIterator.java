package java.text;

public final class StringCharacterIterator implements CharacterIterator {
    private String text;
    private int at;

    public StringCharacterIterator(String text) {
        this(text, 0);
    }

    public StringCharacterIterator(String text, int at) {
        this.text = text;
        this.at = at;
    }

    public void setText(String text) {
        this.text = text;
        at = 0;
    }

    public char first() {
        return setIndex(0);
    }

    public char last() {
        return setIndex(Math.max(0, text.length() - 1));
    }

    public char current() {
        return at < text.length() ? text.charAt(at) : DONE;
    }

    public char next() {
        if (at < text.length()) at++;
        return current();
    }

    public char previous() {
        if (at == 0) return DONE;
        at--;
        return current();
    }

    public char setIndex(int to) {
        if (to < 0 || to > text.length()) throw new IllegalArgumentException("Invalid index");
        at = to;
        return current();
    }

    public int getBeginIndex() {
        return 0;
    }

    public int getEndIndex() {
        return text.length();
    }

    public int getIndex() {
        return at;
    }

    public Object clone() {
        return new StringCharacterIterator(text, at);
    }
}
