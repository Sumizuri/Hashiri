package java.nio;

import java.util.Arrays;

public class ByteBuffer extends Buffer implements Comparable<ByteBuffer> {
    private final byte[] items;
    private final int start;
    private boolean small;

    private ByteBuffer(byte[] items, int start, int position, int limit, int capacity) {
        super(position, limit, capacity);
        this.items = items;
        this.start = start;
    }

    public static ByteBuffer allocate(int size) {
        return wrap(new byte[size]);
    }

    public static ByteBuffer allocateDirect(int size) {
        return allocate(size);
    }

    public static ByteBuffer wrap(byte[] items) {
        return wrap(items, 0, items.length);
    }

    public static ByteBuffer wrap(byte[] items, int from, int length) {
        return new ByteBuffer(items, 0, from, from + length, items.length);
    }

    public final ByteOrder order() {
        return small ? ByteOrder.LITTLE_ENDIAN : ByteOrder.BIG_ENDIAN;
    }

    public final ByteBuffer order(ByteOrder order) {
        small = order == ByteOrder.LITTLE_ENDIAN;
        return this;
    }

    public ByteBuffer slice() {
        return new ByteBuffer(items, start + position, 0, remaining(), remaining());
    }

    public ByteBuffer duplicate() {
        return new ByteBuffer(items, start, position, limit, capacity);
    }

    public ByteBuffer asReadOnlyBuffer() {
        return new ByteBuffer(Arrays.copyOf(items, items.length), start, position, limit, capacity);
    }

    public final byte[] array() {
        return items;
    }

    public final int arrayOffset() {
        return start;
    }

    public final boolean hasArray() {
        return true;
    }

    // Moves on by some bytes and says where they start.
    private int take(int count, boolean fills) {
        if (remaining() < count) throw fills ? new BufferOverflowException() : new BufferUnderflowException();
        position += count;
        return position - count;
    }

    private int at(int index, int count) {
        if (index < 0 || index + count > limit) throw new IndexOutOfBoundsException();
        return start + index;
    }

    private long read(int index, int count) {
        int from = at(index, count);
        long out = 0;
        for (int i = 0; i < count; i++) out = out << 8 | items[from + (small ? count - 1 - i : i)] & 255;
        return out;
    }

    private ByteBuffer write(int index, long value, int count) {
        int from = at(index, count);
        for (int i = 0; i < count; i++) items[from + (small ? i : count - 1 - i)] = (byte) (value >> i * 8);
        return this;
    }

    public byte get() {
        return items[start + take(1, false)];
    }

    public byte get(int at) {
        return items[at(at, 1)];
    }

    public ByteBuffer get(byte[] out) {
        return get(out, 0, out.length);
    }

    public ByteBuffer get(byte[] out, int from, int length) {
        System.arraycopy(items, start + take(length, false), out, from, length);
        return this;
    }

    public ByteBuffer put(byte b) {
        items[start + take(1, true)] = b;
        return this;
    }

    public ByteBuffer put(int at, byte b) {
        items[at(at, 1)] = b;
        return this;
    }

    public final ByteBuffer put(byte[] in) {
        return put(in, 0, in.length);
    }

    public ByteBuffer put(byte[] in, int from, int length) {
        System.arraycopy(in, from, items, start + take(length, true), length);
        return this;
    }

    public ByteBuffer put(ByteBuffer from) {
        byte[] all = new byte[from.remaining()];
        from.get(all);
        return put(all);
    }

    public short getShort() {
        return (short) read(take(2, false), 2);
    }

    public short getShort(int at) {
        return (short) read(at, 2);
    }

    public char getChar() {
        return (char) read(take(2, false), 2);
    }

    public char getChar(int at) {
        return (char) read(at, 2);
    }

    public int getInt() {
        return (int) read(take(4, false), 4);
    }

    public int getInt(int at) {
        return (int) read(at, 4);
    }

    public long getLong() {
        return read(take(8, false), 8);
    }

    public long getLong(int at) {
        return read(at, 8);
    }

    public float getFloat() {
        return Float.intBitsToFloat(getInt());
    }

    public float getFloat(int at) {
        return Float.intBitsToFloat(getInt(at));
    }

    public double getDouble() {
        return Double.longBitsToDouble(getLong());
    }

    public double getDouble(int at) {
        return Double.longBitsToDouble(getLong(at));
    }

    public ByteBuffer putShort(short v) {
        return write(take(2, true), v, 2);
    }

    public ByteBuffer putShort(int at, short v) {
        return write(at, v, 2);
    }

    public ByteBuffer putChar(char v) {
        return write(take(2, true), v, 2);
    }

    public ByteBuffer putInt(int v) {
        return write(take(4, true), v, 4);
    }

    public ByteBuffer putInt(int at, int v) {
        return write(at, v, 4);
    }

    public ByteBuffer putLong(long v) {
        return write(take(8, true), v, 8);
    }

    public ByteBuffer putLong(int at, long v) {
        return write(at, v, 8);
    }

    public ByteBuffer putFloat(float v) {
        return putInt(Float.floatToIntBits(v));
    }

    public ByteBuffer putDouble(double v) {
        return putLong(Double.doubleToLongBits(v));
    }

    public IntBuffer asIntBuffer() {
        int[] all = new int[remaining() / 4];
        for (int i = 0; i < all.length; i++) all[i] = getInt(position + i * 4);
        return IntBuffer.wrap(all);
    }

    public ByteBuffer compact() {
        int left = remaining();
        System.arraycopy(items, start + position, items, start, left);
        position = left;
        limit = capacity;
        return this;
    }

    public ByteBuffer position(int to) {
        super.position(to);
        return this;
    }

    public ByteBuffer limit(int to) {
        super.limit(to);
        return this;
    }

    public ByteBuffer flip() {
        super.flip();
        return this;
    }

    public ByteBuffer clear() {
        super.clear();
        return this;
    }

    public ByteBuffer rewind() {
        super.rewind();
        return this;
    }

    public ByteBuffer mark() {
        super.mark();
        return this;
    }

    public ByteBuffer reset() {
        super.reset();
        return this;
    }

    public int compareTo(ByteBuffer o) {
        int n = Math.min(remaining(), o.remaining());
        for (int i = 0; i < n; i++) {
            int side = Byte.compare(get(position + i), o.get(o.position + i));
            if (side != 0) return side;
        }
        return remaining() - o.remaining();
    }

    public boolean equals(Object o) {
        return o instanceof ByteBuffer && compareTo((ByteBuffer) o) == 0;
    }

    public int hashCode() {
        int hash = 1;
        for (int i = limit - 1; i >= position; i--) hash = 31 * hash + get(i);
        return hash;
    }
}
