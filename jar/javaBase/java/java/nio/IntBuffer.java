package java.nio;

public class IntBuffer extends Buffer {
    private final int[] items;

    private IntBuffer(int[] items) {
        super(0, items.length, items.length);
        this.items = items;
    }

    public static IntBuffer wrap(int[] items) {
        return new IntBuffer(items);
    }

    public static IntBuffer allocate(int size) {
        return new IntBuffer(new int[size]);
    }

    public int get() {
        return items[position++];
    }

    public int get(int at) {
        return items[at];
    }

    public IntBuffer get(int[] out) {
        System.arraycopy(items, position, out, 0, out.length);
        position += out.length;
        return this;
    }

    public IntBuffer put(int v) {
        items[position++] = v;
        return this;
    }

    public IntBuffer put(int[] in) {
        System.arraycopy(in, 0, items, position, in.length);
        position += in.length;
        return this;
    }

    public final int[] array() {
        return items;
    }
}
