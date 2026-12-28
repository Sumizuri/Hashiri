package java.util;

import java.util.function.Consumer;

public interface Spliterator<T> {
    int ORDERED = 16;
    int DISTINCT = 1;
    int SORTED = 4;
    int SIZED = 64;
    int NONNULL = 256;
    int IMMUTABLE = 1024;

    boolean tryAdvance(Consumer<? super T> action);

    default void forEachRemaining(Consumer<? super T> action) {
        while (tryAdvance(action)) ;
    }

    Spliterator<T> trySplit();

    long estimateSize();

    int characteristics();
}
