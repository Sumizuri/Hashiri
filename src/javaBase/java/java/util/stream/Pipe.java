package java.util.stream;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.function.BinaryOperator;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Predicate;

// A stream over an iterator, where each step takes one item at a time from the step before.
final class Pipe<T> implements Stream<T> {
    private final Iterator<? extends T> from;

    Pipe(Iterator<? extends T> from) {
        this.from = from;
    }

    private abstract static class Look<R> implements Iterator<R> {
        private R ready;
        private boolean has;

        // Puts the next item in place and says whether there was one.
        abstract boolean find();

        final boolean give(R item) {
            ready = item;
            return true;
        }

        public final boolean hasNext() {
            return has || (has = find());
        }

        public final R next() {
            if (!hasNext()) throw new NoSuchElementException();
            has = false;
            return ready;
        }
    }

    @SuppressWarnings("unchecked")
    public Iterator<T> iterator() {
        return (Iterator<T>) from;
    }

    public Stream<T> filter(Predicate<? super T> keep) {
        return new Pipe<>(new Look<T>() {
            boolean find() {
                while (from.hasNext()) {
                    T item = from.next();
                    if (keep.test(item)) return give(item);
                }
                return false;
            }
        });
    }

    public <R> Stream<R> map(Function<? super T, ? extends R> change) {
        return new Pipe<>(new Iterator<R>() {
            public boolean hasNext() {
                return from.hasNext();
            }

            public R next() {
                return change.apply(from.next());
            }
        });
    }

    public <R> Stream<R> flatMap(Function<? super T, ? extends Stream<? extends R>> change) {
        return new Pipe<>(new Look<R>() {
            private Iterator<? extends R> inner;

            boolean find() {
                while (inner == null || !inner.hasNext()) {
                    if (!from.hasNext()) return false;
                    Stream<? extends R> next = change.apply(from.next());
                    inner = next == null ? null : next.iterator();
                }
                return give(inner.next());
            }
        });
    }

    public Stream<T> peek(Consumer<? super T> look) {
        return map(item -> {
            look.accept(item);
            return item;
        });
    }

    public Stream<T> distinct() {
        HashSet<T> seen = new HashSet<>();
        return filter(seen::add);
    }

    public Stream<T> sorted() {
        return sorted(null);
    }

    public Stream<T> sorted(Comparator<? super T> order) {
        ArrayList<T> all = all();
        all.sort(order);
        return new Pipe<>(all.iterator());
    }

    public Stream<T> limit(long most) {
        return new Pipe<>(new Look<T>() {
            private long left = most;

            boolean find() {
                return left-- > 0 && from.hasNext() && give(from.next());
            }
        });
    }

    public Stream<T> skip(long count) {
        return new Pipe<>(new Look<T>() {
            private long left = count;

            boolean find() {
                for (; left > 0 && from.hasNext(); left--) from.next();
                return from.hasNext() && give(from.next());
            }
        });
    }

    public void forEach(Consumer<? super T> action) {
        while (from.hasNext()) action.accept(from.next());
    }

    public void forEachOrdered(Consumer<? super T> action) {
        forEach(action);
    }

    public <R, A> R collect(Collector<? super T, A, R> how) {
        A box = how.supplier().get();
        while (from.hasNext()) how.accumulator().accept(box, from.next());
        return how.finisher().apply(box);
    }

    private ArrayList<T> all() {
        ArrayList<T> all = new ArrayList<>();
        while (from.hasNext()) all.add(from.next());
        return all;
    }

    public List<T> toList() {
        return all();
    }

    public Object[] toArray() {
        return all().toArray();
    }

    public <A> A[] toArray(IntFunction<A[]> make) {
        ArrayList<T> all = all();
        return all.toArray(make.apply(all.size()));
    }

    public T reduce(T start, BinaryOperator<T> join) {
        T out = start;
        while (from.hasNext()) out = join.apply(out, from.next());
        return out;
    }

    public long count() {
        long n = 0;
        for (; from.hasNext(); from.next()) n++;
        return n;
    }

    public boolean anyMatch(Predicate<? super T> test) {
        while (from.hasNext()) if (test.test(from.next())) return true;
        return false;
    }

    public boolean allMatch(Predicate<? super T> test) {
        while (from.hasNext()) if (!test.test(from.next())) return false;
        return true;
    }

    public boolean noneMatch(Predicate<? super T> test) {
        return !anyMatch(test);
    }

    public Optional<T> findFirst() {
        return from.hasNext() ? Optional.of(from.next()) : Optional.empty();
    }

    public Optional<T> findAny() {
        return findFirst();
    }

    public Optional<T> min(Comparator<? super T> order) {
        if (!from.hasNext()) return Optional.empty();
        T best = from.next();
        while (from.hasNext()) {
            T item = from.next();
            if (order.compare(item, best) < 0) best = item;
        }
        return Optional.of(best);
    }

    public Optional<T> max(Comparator<? super T> order) {
        return min((a, b) -> order.compare(b, a));
    }
}
