package java.lang.ref;

// Keeps its object for as long as the source lives, as a source is small and closed soon.
public abstract class Reference<T> {
    private T held;

    Reference(T held) {
        this.held = held;
    }

    public T get() {
        return held;
    }

    public void clear() {
        held = null;
    }
}
