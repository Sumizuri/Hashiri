package java.nio;

import java.util.Arrays;

public class CharBuffer extends Buffer implements CharSequence {
    private final char[] items;
    private final int start;

    private CharBuffer(char[] items, int start, int position, int limit, int capacity) {
        super(position, limit, capacity);
        this.items = items;
        this.start = start;
    }

    public static CharBuffer allocate(int size) {
        return wrap(new char[size]);
    }

    public static CharBuffer wrap(char[] items) {
        return new CharBuffer(items, 0, 0, items.length, items.length);
    }

    public static CharBuffer wrap(char[] items, int from, int length) {
        return new CharBuffer(items, 0, from, from + length, items.length);
    }

    public static CharBuffer wrap(CharSequence text) {
        return wrap(text.toString().toCharArray());
    }

    public CharBuffer slice() {
        return new CharBuffer(items, start + position, 0, remaining(), remaining());
    }

    public char get() {
        return items[start + position++];
    }

    public CharBuffer put(char c) {
        items[start + position++] = c;
        return this;
    }

    // Takes as much of a text as fits and says how much that was.
    public int fill(String text, int from) {
        int count = Math.min(remaining(), text.length() - from);
        text.getChars(from, from + count, items, start + position);
        position += count;
        return count;
    }

    public final char[] array() {
        return items;
    }

    public final int arrayOffset() {
        return start;
    }

    public int length() {
        return remaining();
    }

    public char charAt(int at) {
        return items[start + position + at];
    }

    public CharBuffer subSequence(int from, int to) {
        return new CharBuffer(items, start, position + from, position + to, capacity);
    }

    public String toString() {
        return new String(items, start + position, remaining());
    }

    public final boolean hasArray() {
        return true;
    }

    public static CharBuffer wrap(CharSequence text, int from, int to) {
        char[] all = text.toString().toCharArray();
        return new CharBuffer(all, 0, from, to, all.length);
    }

    public CharBuffer put(String text) {
        fill(text, 0);
        return this;
    }

    public CharBuffer get(char[] out) {
        for (int i = 0; i < out.length; i++) out[i] = get();
        return this;
    }

    public CharBuffer append(CharSequence text) {
        return put(text.toString());
    }
}
