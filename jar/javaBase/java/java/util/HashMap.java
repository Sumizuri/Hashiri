package java.util;

// Keeps its entries in the order they came, over a table that JavaScript holds.
public class HashMap<K, V> extends AbstractMap<K, V> implements Cloneable {
    static class Node<K, V> extends AbstractMap.SimpleEntry<K, V> {
        Node<K, V> before;
        Node<K, V> after;
        Node<K, V> twin;
        boolean gone;

        Node(K key, V value) {
            super(key, value);
        }
    }

    private Object table = newTable();
    private Node<K, V> first;
    private Node<K, V> last;
    private int size;
    private int changes;

    public HashMap() {
    }

    public HashMap(int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("Illegal initial capacity: " + capacity);
    }

    public HashMap(int capacity, float load) {
        this(capacity);
    }

    public HashMap(Map<? extends K, ? extends V> m) {
        putAll(m);
    }

    private static native Object newTable();

    // The first entry in the same place as this key, or null.
    private static native Object place(Object table, Object key);

    private static native void place(Object table, Object key, Object node);

    @SuppressWarnings("unchecked")
    private Node<K, V> find(Object key) {
        Node<K, V> at = (Node<K, V>) place(table, key);
        while (at != null && !Objects.equals(at.getKey(), key)) at = at.twin;
        return at;
    }

    void used(Node<K, V> node) {
    }

    boolean tooOld(Map.Entry<K, V> eldest) {
        return false;
    }

    void moveToEnd(Node<K, V> node) {
        if (node == last) return;
        changes++;
        unchain(node);
        chain(node);
    }

    private void chain(Node<K, V> node) {
        node.before = last;
        node.after = null;
        if (last == null) first = node;
        else last.after = node;
        last = node;
    }

    private void unchain(Node<K, V> node) {
        if (node.before == null) first = node.after;
        else node.before.after = node.after;
        if (node.after == null) last = node.before;
        else node.after.before = node.before;
    }

    @SuppressWarnings("unchecked")
    private void drop(Node<K, V> node) {
        Node<K, V> at = (Node<K, V>) place(table, node.getKey());
        if (at == node) {
            place(table, node.getKey(), node.twin);
        } else {
            while (at.twin != node) at = at.twin;
            at.twin = node.twin;
        }
        unchain(node);
        node.gone = true;
        size--;
        changes++;
    }

    public int size() {
        return size;
    }

    public boolean containsKey(Object key) {
        return find(key) != null;
    }

    public V get(Object key) {
        Node<K, V> node = find(key);
        if (node == null) return null;
        used(node);
        return node.getValue();
    }

    @SuppressWarnings("unchecked")
    public V put(K key, V value) {
        Node<K, V> node = find(key);
        if (node != null) {
            V old = node.setValue(value);
            used(node);
            return old;
        }
        node = new Node<>(key, value);
        node.twin = (Node<K, V>) place(table, key);
        place(table, key, node);
        chain(node);
        size++;
        changes++;
        if (tooOld(first)) drop(first);
        return null;
    }

    public V remove(Object key) {
        Node<K, V> node = find(key);
        if (node == null) return null;
        drop(node);
        return node.getValue();
    }

    public void clear() {
        table = newTable();
        first = null;
        last = null;
        size = 0;
        changes++;
    }

    public Object clone() {
        return new HashMap<>(this);
    }

    public Set<Map.Entry<K, V>> entrySet() {
        return new Entries();
    }

    private class Entries extends AbstractSet<Map.Entry<K, V>> {
        public int size() {
            return size;
        }

        public void clear() {
            HashMap.this.clear();
        }

        public boolean contains(Object o) {
            if (!(o instanceof Map.Entry)) return false;
            Node<K, V> node = find(((Map.Entry<?, ?>) o).getKey());
            return node != null && node.equals(o);
        }

        public Iterator<Map.Entry<K, V>> iterator() {
            return new Steps();
        }
    }

    protected boolean loose$() {
        return false;
    }

    private class Steps implements Iterator<Map.Entry<K, V>> {
        private Node<K, V> next = first;
        private Node<K, V> at;
        private int seen = changes;

        public boolean hasNext() {
            return next != null;
        }

        public Map.Entry<K, V> next() {
            if (seen != changes && !loose$()) throw new ConcurrentModificationException();
            if (next == null) throw new NoSuchElementException();
            at = next;
            next = next.after;
            return at;
        }

        public void remove() {
            if (at == null) throw new IllegalStateException();
            if (!at.gone) drop(at);
            at = null;
            seen = changes;
        }
    }
}
