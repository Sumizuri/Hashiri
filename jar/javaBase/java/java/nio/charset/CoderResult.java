package java.nio.charset;

public final class CoderResult {
    public static final CoderResult UNDERFLOW = new CoderResult();
    public static final CoderResult OVERFLOW = new CoderResult();

    private CoderResult() {
    }

    public boolean isUnderflow() {
        return this == UNDERFLOW;
    }

    public boolean isOverflow() {
        return this == OVERFLOW;
    }

    public boolean isError() {
        return false;
    }

    public void throwException() {
    }
}
