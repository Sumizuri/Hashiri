package java.lang.reflect;

public class UndeclaredThrowableException extends RuntimeException {
    public UndeclaredThrowableException(Throwable from) {
        super(null, from);
    }

    public Throwable getUndeclaredThrowable() {
        return getCause();
    }
}
