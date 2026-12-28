package java.util.stream;

import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.function.Supplier;

public interface Collector<T, A, R> {
    enum Characteristics {
        CONCURRENT, UNORDERED, IDENTITY_FINISH
    }

    Supplier<A> supplier();

    BiConsumer<A, T> accumulator();

    BinaryOperator<A> combiner();

    Function<A, R> finisher();

    Set<Characteristics> characteristics();

    @SuppressWarnings("unchecked")
    static <T, R> Collector<T, R, R> of(Supplier<R> start, BiConsumer<R, T> add, BinaryOperator<R> join, Characteristics... kinds) {
        return new Collectors.Made<>(start, add, join, v -> v);
    }

    static <T, A, R> Collector<T, A, R> of(Supplier<A> start, BiConsumer<A, T> add, BinaryOperator<A> join, Function<A, R> end, Characteristics... kinds) {
        return new Collectors.Made<>(start, add, join, end);
    }
}
