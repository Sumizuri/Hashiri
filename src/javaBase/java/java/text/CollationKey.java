package java.text;

public class CollationKey implements Comparable<CollationKey> {
    private final Collator by;
    private final String text;

    CollationKey(Collator by, String text) {
        this.by = by;
        this.text = text;
    }

    public String getSourceString() {
        return text;
    }

    public int compareTo(CollationKey o) {
        return by.compare(text, o.text);
    }

    public boolean equals(Object o) {
        return o instanceof CollationKey && compareTo((CollationKey) o) == 0;
    }

    public int hashCode() {
        return text.toLowerCase().hashCode();
    }
}
