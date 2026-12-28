package java.text;

public class ParseException extends Exception {
    private final int at;

    public ParseException(String message, int at) {
        super(message);
        this.at = at;
    }

    public int getErrorOffset() {
        return at;
    }
}
