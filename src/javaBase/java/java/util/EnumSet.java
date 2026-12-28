package java.util;

public class EnumSet<E extends Enum<E>> extends AbstractSet<E> implements Cloneable {
    private final Class<E> type;
    private final E[] all;
    private final boolean[] has;
    private int size;

    private EnumSet(Class<E> type) {
        this.type = type;
        this.all = type.getEnumConstants();
        this.has = new boolean[all.length];
    }

    public static <E extends Enum<E>> EnumSet<E> noneOf(Class<E> type) {
        return new EnumSet<>(type);
    }

    public static <E extends Enum<E>> EnumSet<E> allOf(Class<E> type) {
        EnumSet<E> out = new EnumSet<>(type);
        for (E each : out.all) out.add(each);
        return out;
    }

    public static <E extends Enum<E>> EnumSet<E> copyOf(EnumSet<E> from) {
        return from.clone();
    }

    public static <E extends Enum<E>> EnumSet<E> copyOf(Collection<E> from) {
        if (from instanceof EnumSet) return ((EnumSet<E>) from).clone();
        if (from.isEmpty()) throw new IllegalArgumentException("Collection is empty");
        EnumSet<E> out = null;
        for (E each : from) {
            if (out == null) out = of(each);
            else out.add(each);
        }
        return out;
    }

    public static <E extends Enum<E>> EnumSet<E> complementOf(EnumSet<E> from) {
        EnumSet<E> out = new EnumSet<>(from.type);
        for (E each : out.all) if (!from.contains(each)) out.add(each);
        return out;
    }

    public static <E extends Enum<E>> EnumSet<E> of(E a) {
        EnumSet<E> out = new EnumSet<>(a.getDeclaringClass());
        out.add(a);
        return out;
    }

    public static <E extends Enum<E>> EnumSet<E> of(E a, E b) {
        EnumSet<E> out = of(a);
        out.add(b);
        return out;
    }

    public static <E extends Enum<E>> EnumSet<E> of(E a, E b, E c) {
        EnumSet<E> out = of(a, b);
        out.add(c);
        return out;
    }

    public static <E extends Enum<E>> EnumSet<E> of(E a, E b, E c, E d) {
        EnumSet<E> out = of(a, b, c);
        out.add(d);
        return out;
    }

    public static <E extends Enum<E>> EnumSet<E> of(E a, E b, E c, E d, E e) {
        EnumSet<E> out = of(a, b, c, d);
        out.add(e);
        return out;
    }

    @SafeVarargs
    public static <E extends Enum<E>> EnumSet<E> of(E a, E... more) {
        EnumSet<E> out = of(a);
        for (E each : more) out.add(each);
        return out;
    }

    public static <E extends Enum<E>> EnumSet<E> range(E from, E to) {
        EnumSet<E> out = new EnumSet<>(from.getDeclaringClass());
        for (int i = from.ordinal(); i <= to.ordinal(); i++) out.add(out.all[i]);
        return out;
    }

    public EnumSet<E> clone() {
        EnumSet<E> out = new EnumSet<>(type);
        for (E each : this) out.add(each);
        return out;
    }

    public int size() {
        return size;
    }

    private int place(Object o) {
        return o instanceof Enum && ((Enum<?>) o).getDeclaringClass() == (Object) type ? ((Enum<?>) o).ordinal() : -1;
    }

    public boolean contains(Object o) {
        int at = place(o);
        return at >= 0 && has[at];
    }

    public boolean add(E e) {
        int at = e.ordinal();
        if (has[at]) return false;
        has[at] = true;
        size++;
        return true;
    }

    public boolean remove(Object o) {
        int at = place(o);
        if (at < 0 || !has[at]) return false;
        has[at] = false;
        size--;
        return true;
    }

    public void clear() {
        Arrays.fill(has, false);
        size = 0;
    }

    public Iterator<E> iterator() {
        return new Iterator<E>() {
            private int next;
            private int last = -1;

            public boolean hasNext() {
                while (next < has.length && !has[next]) next++;
                return next < has.length;
            }

            public E next() {
                if (!hasNext()) throw new NoSuchElementException();
                last = next++;
                return all[last];
            }

            public void remove() {
                if (last < 0) throw new IllegalStateException();
                EnumSet.this.remove(all[last]);
                last = -1;
            }
        };
    }
}
