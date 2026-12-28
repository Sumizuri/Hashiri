package java.util;

import java.util.function.Predicate;

public class Collections {
    public static final List EMPTY_LIST = new Fixed<>(new ArrayList<>(0));
    public static final Map EMPTY_MAP = new FixedMap<>(new HashMap<>());
    public static final Set EMPTY_SET = new FixedSet<>(new HashSet<>());

    private Collections() {
    }

    @SuppressWarnings("unchecked")
    static int compare(Object a, Object b, Comparator<?> order) {
        return order == null ? ((Comparable<Object>) a).compareTo(b) : ((Comparator<Object>) order).compare(a, b);
    }

    @SuppressWarnings("unchecked")
    public static <T> List<T> emptyList() {
        return EMPTY_LIST;
    }

    @SuppressWarnings("unchecked")
    public static <K, V> Map<K, V> emptyMap() {
        return EMPTY_MAP;
    }

    @SuppressWarnings("unchecked")
    public static <T> Set<T> emptySet() {
        return EMPTY_SET;
    }

    public static <T> Iterator<T> emptyIterator() {
        return Collections.<T>emptyList().iterator();
    }

    public static <T> List<T> singletonList(T item) {
        ArrayList<T> list = new ArrayList<>(1);
        list.add(item);
        return new Fixed<>(list);
    }

    public static <T> Set<T> singleton(T item) {
        Set<T> set = new HashSet<>();
        set.add(item);
        return new FixedSet<>(set);
    }

    public static <K, V> Map<K, V> singletonMap(K key, V value) {
        Map<K, V> map = new HashMap<>();
        map.put(key, value);
        return new FixedMap<>(map);
    }

    @SuppressWarnings("unchecked")
    public static <T> List<T> unmodifiableList(List<? extends T> list) {
        return new Fixed<>((List<T>) list);
    }

    @SuppressWarnings("unchecked")
    public static <T> Set<T> unmodifiableSet(Set<? extends T> set) {
        return new FixedSet<>((Set<T>) set);
    }

    @SuppressWarnings("unchecked")
    public static <T> Collection<T> unmodifiableCollection(Collection<? extends T> items) {
        return new FixedItems<>((Collection<T>) items);
    }

    @SuppressWarnings("unchecked")
    public static <K, V> Map<K, V> unmodifiableMap(Map<? extends K, ? extends V> map) {
        return new FixedMap<>((Map<K, V>) map);
    }

    public static <T> List<T> synchronizedList(List<T> list) {
        return list;
    }

    public static <K, V> Map<K, V> synchronizedMap(Map<K, V> map) {
        return map;
    }

    public static <T> Set<T> synchronizedSet(Set<T> set) {
        return set;
    }

    public static <T> Collection<T> synchronizedCollection(Collection<T> items) {
        return items;
    }

    public static <T extends Comparable<? super T>> void sort(List<T> list) {
        list.sort(null);
    }

    public static <T> void sort(List<T> list, Comparator<? super T> order) {
        list.sort(order);
    }

    public static void reverse(List<?> list) {
        @SuppressWarnings("unchecked")
        List<Object> items = (List<Object>) list;
        for (int i = 0, j = items.size() - 1; i < j; i++, j--) items.set(i, items.set(j, items.get(i)));
    }

    public static void shuffle(List<?> list, Random random) {
        @SuppressWarnings("unchecked")
        List<Object> items = (List<Object>) list;
        for (int i = items.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            items.set(i, items.set(j, items.get(i)));
        }
    }

    public static <T> int binarySearch(List<? extends T> list, T key, Comparator<? super T> order) {
        int low = 0;
        int high = list.size() - 1;
        while (low <= high) {
            int middle = (low + high) >>> 1;
            int side = compare(list.get(middle), key, order);
            if (side == 0) return middle;
            if (side < 0) low = middle + 1;
            else high = middle - 1;
        }
        return -low - 1;
    }

    @SafeVarargs
    public static <T> boolean addAll(Collection<? super T> items, T... more) {
        boolean changed = false;
        for (T t : more) changed |= items.add(t);
        return changed;
    }

    public static <T> Comparator<T> reverseOrder() {
        return (a, b) -> compare(b, a, null);
    }

    public static <T> Comparator<T> reverseOrder(Comparator<T> order) {
        return (a, b) -> compare(b, a, order);
    }

    public static <T> List<T> nCopies(int count, T item) {
        ArrayList<T> list = new ArrayList<>(count);
        for (int i = 0; i < count; i++) list.add(item);
        return new Fixed<>(list);
    }

    public static <E> Set<E> newSetFromMap(Map<E, Boolean> map) {
        return new AbstractSet<E>() {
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

            public Iterator<E> iterator() {
                return map.keySet().iterator();
            }
        };
    }

    private static UnsupportedOperationException fixed() {
        return new UnsupportedOperationException();
    }

    private static class FixedItems<E> extends AbstractCollection<E> {
        final Collection<E> items;

        FixedItems(Collection<E> items) {
            this.items = Objects.requireNonNull(items);
        }

        public int size() {
            return items.size();
        }

        public boolean contains(Object o) {
            return items.contains(o);
        }

        public Object[] toArray() {
            return items.toArray();
        }

        public boolean remove(Object o) {
            throw fixed();
        }

        public boolean removeIf(Predicate<? super E> filter) {
            throw fixed();
        }

        public void clear() {
            throw fixed();
        }

        public Iterator<E> iterator() {
            Iterator<E> it = items.iterator();
            return new Iterator<E>() {
                public boolean hasNext() {
                    return it.hasNext();
                }

                public E next() {
                    return it.next();
                }
            };
        }
    }

    private static class FixedSet<E> extends FixedItems<E> implements Set<E> {
        FixedSet(Set<E> items) {
            super(items);
        }

        public boolean equals(Object o) {
            return o == this || items.equals(o);
        }

        public int hashCode() {
            return items.hashCode();
        }
    }

    private static class Fixed<E> extends AbstractList<E> implements RandomAccess {
        private final List<E> list;

        Fixed(List<E> list) {
            this.list = Objects.requireNonNull(list);
        }

        public int size() {
            return list.size();
        }

        public E get(int index) {
            return list.get(index);
        }

        public Object[] toArray() {
            return list.toArray();
        }

        public void sort(Comparator<? super E> order) {
            throw fixed();
        }

        public void clear() {
            throw fixed();
        }

        public boolean remove(Object o) {
            throw fixed();
        }
    }

    private static class FixedMap<K, V> extends AbstractMap<K, V> {
        private final Map<K, V> map;

        FixedMap(Map<K, V> map) {
            this.map = Objects.requireNonNull(map);
        }

        public int size() {
            return map.size();
        }

        public boolean containsKey(Object key) {
            return map.containsKey(key);
        }

        public V get(Object key) {
            return map.get(key);
        }

        public V remove(Object key) {
            throw fixed();
        }

        public void clear() {
            throw fixed();
        }

        public Set<Map.Entry<K, V>> entrySet() {
            return new FixedSet<>(map.entrySet());
        }
    }

    public static <T> void fill(List<? super T> list, T value) {
        for (int i = 0; i < list.size(); i++) list.set(i, value);
    }

    public static <T> ArrayList<T> list(Enumeration<T> from) {
        ArrayList<T> out = new ArrayList<>();
        while (from.hasMoreElements()) out.add(from.nextElement());
        return out;
    }

    public static void shuffle(List<?> list) {
        shuffle(list, new Random());
    }

    public static <T> Enumeration<T> enumeration(Collection<T> from) {
        Iterator<T> items = from.iterator();
        return new Enumeration<T>() {
            public boolean hasMoreElements() {
                return items.hasNext();
            }

            public T nextElement() {
                return items.next();
            }
        };
    }
}
