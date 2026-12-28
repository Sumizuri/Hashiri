package java.text;

public abstract class Format implements Cloneable {
    abstract String text(Object value);

    public final String format(Object value) {
        return text(value);
    }

    public Object clone() {
        return this;
    }
}
