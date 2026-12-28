package java.util;

// Nothing registers itself here, so every search for services comes back empty.
public final class ServiceLoader<S> implements Iterable<S> {
    private ServiceLoader() {
    }

    public static <S> ServiceLoader<S> load(Class<S> type) {
        return new ServiceLoader<>();
    }

    public static <S> ServiceLoader<S> load(Class<S> type, ClassLoader from) {
        return new ServiceLoader<>();
    }

    public Iterator<S> iterator() {
        return Collections.<S>emptyList().iterator();
    }

    public void reload() {
    }
}
