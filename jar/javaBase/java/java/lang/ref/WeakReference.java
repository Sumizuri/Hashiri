package java.lang.ref;

public class WeakReference<T> extends Reference<T> {
    public WeakReference(T held) {
        super(held);
    }
}
