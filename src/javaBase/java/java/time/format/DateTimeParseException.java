package java.time.format;

public class DateTimeParseException extends java.time.DateTimeException {
    private final String text;
    private final int at;

    public DateTimeParseException(String message, CharSequence text, int at) {
        super(message);
        this.text = text.toString();
        this.at = at;
    }

    public DateTimeParseException(String message, CharSequence text, int at, Throwable cause) {
        super(message, cause);
        this.text = text.toString();
        this.at = at;
    }

    public String getParsedString() {
        return text;
    }

    public int getErrorIndex() {
        return at;
    }
}
