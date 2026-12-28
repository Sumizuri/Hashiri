package java.util;

// Fixed maps made from keys and values that stand next to each other.
class Pairs {
    @SuppressWarnings("unchecked")
    static <K, V> Map<K, V> of(Object... all) {
        HashMap<K, V> out = new LinkedHashMap<>();
        for (int i = 0; i < all.length; i += 2) {
            if (out.put((K) Objects.requireNonNull(all[i]), (V) Objects.requireNonNull(all[i + 1])) != null) throw new IllegalArgumentException("duplicate key: " + all[i]);
        }
        return Collections.unmodifiableMap(out);
    }
}
