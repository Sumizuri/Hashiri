package java.util.stream;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.function.Supplier;

public final class Collectors {
    private Collectors() {
    }

    static final class Made<T, A, R> implements Collector<T, A, R> {
        private final Supplier<A> start;
        private final BiConsumer<A, T> add;
        private final BinaryOperator<A> join;
        private final Function<A, R> end;

        Made(Supplier<A> start, BiConsumer<A, T> add, BinaryOperator<A> join, Function<A, R> end) {
            this.start = start;
            this.add = add;
            this.join = join;
            this.end = end;
        }

        public Supplier<A> supplier() {
            return start;
        }

        public BiConsumer<A, T> accumulator() {
            return add;
        }

        public BinaryOperator<A> combiner() {
            return join;
        }

        public Function<A, R> finisher() {
            return end;
        }

        public Set<Characteristics> characteristics() {
            return Collections.emptySet();
        }
    }

    public static <T, C extends Collection<T>> Collector<T, ?, C> toCollection(Supplier<C> make) {
        return new Made<T, C, C>(make, (all, v) -> all.add(v), null, v -> v);
    }

    public static <T> Collector<T, ?, List<T>> toList() {
        return new Made<T, List<T>, List<T>>(ArrayList::new, (all, v) -> all.add(v), null, v -> v);
    }

    public static <T> Collector<T, ?, Set<T>> toSet() {
        return new Made<T, Set<T>, Set<T>>(HashSet::new, (all, v) -> all.add(v), null, v -> v);
    }

    public static Collector<CharSequence, ?, String> joining() {
        return joining("", "", "");
    }

    public static Collector<CharSequence, ?, String> joining(CharSequence between) {
        return joining(between, "", "");
    }

    public static Collector<CharSequence, ?, String> joining(CharSequence between, CharSequence before, CharSequence after) {
        return new Made<CharSequence, List<CharSequence>, String>(ArrayList::new, (all, v) -> all.add(v), null, all -> before + String.join(between, all) + after);
    }

    public static <T, K, U> Collector<T, ?, Map<K, U>> toMap(Function<? super T, ? extends K> key, Function<? super T, ? extends U> value) {
        return new Made<T, Map<K, U>, Map<K, U>>(HashMap::new, (all, v) -> all.put(key.apply(v), value.apply(v)), null, v -> v);
    }

    public static <T, K> Collector<T, ?, Map<K, List<T>>> groupingBy(Function<? super T, ? extends K> key) {
        return new Made<T, Map<K, List<T>>, Map<K, List<T>>>(HashMap::new, (all, v) -> {
            K k = key.apply(v);
            List<T> list = all.get(k);
            if (list == null) all.put(k, list = new ArrayList<>());
            list.add(v);
        }, null, v -> v);
    }

    public static <T, A, R, S> Collector<T, A, S> collectingAndThen(Collector<T, A, R> first, Function<R, S> then) {
        return new Made<>(first.supplier(), first.accumulator(), first.combiner(), all -> then.apply(first.finisher().apply(all)));
    }
}
