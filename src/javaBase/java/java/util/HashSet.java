package java.util;

public class HashSet<E> extends AbstractSet<E> implements Cloneable {
    private final HashMap<E, Object> map = new HashMap<>();

    public HashSet() {
    }

    public HashSet(int capacity) {
    }

    public HashSet(int capacity, float load) {
    }

    public HashSet(Collection<? extends E> c) {
        addAll(c);
    }

    public int size() {
        return map.size();
    }

    public boolean contains(Object o) {
        return map.containsKey(o);
    }

    public boolean add(E e) {
        return map.put(e, Boolean.TRUE) == null;
    }

    public boolean remove(Object o) {
        return map.remove(o) != null;
    }

    public void clear() {
        map.clear();
    }

    public Iterator<E> iterator() {
        return map.keySet().iterator();
    }

    public Object clone() {
        return new HashSet<>(this);
    }
}
