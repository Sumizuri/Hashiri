package java.util;

import java.util.function.Consumer;

public final class Spliterators {
    private Spliterators() {
    }

    // Holds an iterator, which is all that is needed when nothing runs side by side.
    private static final class Held<T> implements Spliterator<T> {
        private final Iterator<? extends T> items;

        Held(Iterator<? extends T> items) {
            this.items = items;
        }

        public boolean tryAdvance(Consumer<? super T> action) {
            if (!items.hasNext()) return false;
            action.accept(items.next());
            return true;
        }

        public Spliterator<T> trySplit() {
            return null;
        }

        public long estimateSize() {
            return Long.MAX_VALUE;
        }

        public int characteristics() {
            return ORDERED;
        }
    }

    public static <T> Spliterator<T> spliteratorUnknownSize(Iterator<? extends T> items, int kind) {
        return new Held<>(items);
    }

    public static <T> Spliterator<T> spliterator(Iterator<? extends T> items, long size, int kind) {
        return new Held<>(items);
    }

    public static <T> Spliterator<T> spliterator(Collection<? extends T> items, int kind) {
        return new Held<>(items.iterator());
    }

    public static <T> Iterator<T> iterator(Spliterator<? extends T> from) {
        if (from instanceof Held) {
            @SuppressWarnings("unchecked")
            Iterator<T> items = (Iterator<T>) ((Held<?>) from).items;
            return items;
        }
        ArrayDeque<Object> next = new ArrayDeque<>();
        return new Iterator<T>() {
            public boolean hasNext() {
                return !next.isEmpty() || from.tryAdvance(v -> next.add(v == null ? Spliterators.class : v));
            }

            @SuppressWarnings("unchecked")
            public T next() {
                if (!hasNext()) throw new NoSuchElementException();
                Object v = next.poll();
                return v == Spliterators.class ? null : (T) v;
            }
        };
    }
}
