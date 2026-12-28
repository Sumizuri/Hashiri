package java.nio;

public abstract class Buffer {
    int position;
    int limit;
    private int mark = -1;
    final int capacity;

    Buffer(int position, int limit, int capacity) {
        this.position = position;
        this.limit = limit;
        this.capacity = capacity;
    }

    public final int position() {
        return position;
    }

    public Buffer position(int to) {
        position = to;
        return this;
    }

    public final int limit() {
        return limit;
    }

    public Buffer limit(int to) {
        limit = to;
        return this;
    }

    public final int capacity() {
        return capacity;
    }

    public final int remaining() {
        return limit - position;
    }

    public final boolean hasRemaining() {
        return position < limit;
    }

    public Buffer flip() {
        limit = position;
        position = 0;
        return this;
    }

    public Buffer clear() {
        position = 0;
        limit = capacity;
        return this;
    }

    public Buffer rewind() {
        position = 0;
        return this;
    }

    public Buffer mark() {
        mark = position;
        return this;
    }

    public Buffer reset() {
        if (mark < 0) throw new IllegalStateException("no mark was set");
        position = mark;
        return this;
    }

    public boolean isReadOnly() {
        return false;
    }

    public boolean isDirect() {
        return false;
    }
}
