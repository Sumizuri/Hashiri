package java.util;

public class IdentityHashMap<K, V> extends AbstractMap<K, V> {
    private final ArrayList<Map.Entry<K, V>> items = new ArrayList<>();

    public IdentityHashMap() {
    }

    public IdentityHashMap(int capacity) {
    }

    private Map.Entry<K, V> find(Object key) {
        for (int i = 0; i < items.size(); i++) if (items.get(i).getKey() == key) return items.get(i);
        return null;
    }

    public boolean containsKey(Object key) {
        return find(key) != null;
    }

    public V get(Object key) {
        Map.Entry<K, V> e = find(key);
        return e == null ? null : e.getValue();
    }

    public V put(K key, V value) {
        Map.Entry<K, V> e = find(key);
        if (e != null) return e.setValue(value);
        items.add(new SimpleEntry<>(key, value));
        return null;
    }

    public V remove(Object key) {
        Map.Entry<K, V> e = find(key);
        if (e == null) return null;
        items.remove(e);
        return e.getValue();
    }

    public Set<Map.Entry<K, V>> entrySet() {
        return new AbstractSet<Map.Entry<K, V>>() {
            public int size() {
                return items.size();
            }

            public Iterator<Map.Entry<K, V>> iterator() {
                return items.iterator();
            }
        };
    }
}
