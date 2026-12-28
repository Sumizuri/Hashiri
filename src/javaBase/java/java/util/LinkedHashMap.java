package java.util;

public class LinkedHashMap<K, V> extends HashMap<K, V> {
    private boolean byUse;

    public LinkedHashMap() {
    }

    public LinkedHashMap(int capacity) {
        super(capacity);
    }

    public LinkedHashMap(int capacity, float load) {
        super(capacity);
    }

    public LinkedHashMap(int capacity, float load, boolean byUse) {
        super(capacity);
        this.byUse = byUse;
    }

    public LinkedHashMap(Map<? extends K, ? extends V> m) {
        super(m);
    }

    protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        return false;
    }

    boolean tooOld(Map.Entry<K, V> eldest) {
        return removeEldestEntry(eldest);
    }

    void used(Node<K, V> node) {
        if (byUse) moveToEnd(node);
    }
}
