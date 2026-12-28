package java.util;

public class TreeMap<K, V> extends AbstractMap<K, V> implements SortedMap<K, V> {
    private final ArrayList<Map.Entry<K, V>> items = new ArrayList<>();
    private final Comparator<? super K> order;

    public TreeMap() {
        this((Comparator<? super K>) null);
    }

    public TreeMap(Comparator<? super K> order) {
        this.order = order;
    }

    public TreeMap(Map<? extends K, ? extends V> m) {
        this((Comparator<? super K>) null);
        putAll(m);
    }

    // The place of a key, or the place it would go as a negative number.
    private int find(Object key) {
        int low = 0;
        int high = items.size() - 1;
        while (low <= high) {
            int middle = (low + high) >>> 1;
            int side = Collections.compare(items.get(middle).getKey(), key, order);
            if (side == 0) return middle;
            if (side < 0) low = middle + 1;
            else high = middle - 1;
        }
        return -low - 1;
    }

    private Map.Entry<K, V> at(int index) {
        return index >= 0 && index < items.size() ? items.get(index) : null;
    }

    private K key(Map.Entry<K, V> e) {
        return e == null ? null : e.getKey();
    }

    public Comparator<? super K> comparator() {
        return order;
    }

    public boolean containsKey(Object key) {
        return find(key) >= 0;
    }

    public V get(Object key) {
        int at = find(key);
        return at < 0 ? null : items.get(at).getValue();
    }

    public V put(K key, V value) {
        int at = find(key);
        if (at >= 0) return items.get(at).setValue(value);
        items.add(-at - 1, new SimpleEntry<>(key, value));
        return null;
    }

    public V remove(Object key) {
        int at = find(key);
        return at < 0 ? null : items.remove(at).getValue();
    }

    public K firstKey() {
        if (items.isEmpty()) throw new NoSuchElementException();
        return items.get(0).getKey();
    }

    public K lastKey() {
        if (items.isEmpty()) throw new NoSuchElementException();
        return items.get(items.size() - 1).getKey();
    }

    public Map.Entry<K, V> firstEntry() {
        return at(0);
    }

    public Map.Entry<K, V> lastEntry() {
        return at(items.size() - 1);
    }

    public Map.Entry<K, V> floorEntry(K key) {
        int at = find(key);
        return at(at >= 0 ? at : -at - 2);
    }

    public Map.Entry<K, V> ceilingEntry(K key) {
        int at = find(key);
        return at(at >= 0 ? at : -at - 1);
    }

    public K floorKey(K key) {
        return key(floorEntry(key));
    }

    public K ceilingKey(K key) {
        return key(ceilingEntry(key));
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
