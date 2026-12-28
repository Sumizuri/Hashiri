package java.util.stream;

import java.util.Iterator;

public interface BaseStream<T, S extends BaseStream<T, S>> extends AutoCloseable {
    Iterator<T> iterator();

    @SuppressWarnings("unchecked")
    default S sequential() {
        return (S) this;
    }

    @SuppressWarnings("unchecked")
    default S parallel() {
        return (S) this;
    }

    default void close() {
    }
}
