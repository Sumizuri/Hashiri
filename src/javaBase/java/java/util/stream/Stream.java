package java.util.stream;

import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.BinaryOperator;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.function.Supplier;

public interface Stream<T> extends BaseStream<T, Stream<T>> {
    @SafeVarargs
    static <T> Stream<T> of(T... items) {
        return new Pipe<>(Arrays.asList(items).iterator());
    }

    static <T> Stream<T> of(T item) {
        return new Pipe<>(Collections.singletonList(item).iterator());
    }

    static <T> Stream<T> empty() {
        return new Pipe<>(Collections.<T>emptyList().iterator());
    }

    static <T> Stream<T> concat(Stream<? extends T> a, Stream<? extends T> b) {
        return Stream.<Stream<? extends T>>of(a, b).flatMap(s -> s);
    }

    Stream<T> filter(Predicate<? super T> keep);

    <R> Stream<R> map(Function<? super T, ? extends R> change);

    <R> Stream<R> flatMap(Function<? super T, ? extends Stream<? extends R>> change);

    Stream<T> peek(Consumer<? super T> look);

    Stream<T> distinct();

    Stream<T> sorted();

    Stream<T> sorted(Comparator<? super T> order);

    Stream<T> limit(long most);

    Stream<T> skip(long count);

    void forEach(Consumer<? super T> action);

    void forEachOrdered(Consumer<? super T> action);

    <R, A> R collect(Collector<? super T, A, R> how);

    List<T> toList();

    Object[] toArray();

    <A> A[] toArray(IntFunction<A[]> make);

    T reduce(T start, BinaryOperator<T> join);

    long count();

    boolean anyMatch(Predicate<? super T> test);

    boolean allMatch(Predicate<? super T> test);

    boolean noneMatch(Predicate<? super T> test);

    Optional<T> findFirst();

    Optional<T> findAny();

    Optional<T> min(Comparator<? super T> order);

    Optional<T> max(Comparator<? super T> order);
}
