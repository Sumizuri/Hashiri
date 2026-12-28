package java.util;

public class BitSet implements Cloneable {
    private boolean[] bits;

    public BitSet() {
        this(64);
    }

    public BitSet(int size) {
        bits = new boolean[size];
    }

    public boolean get(int at) {
        return at < bits.length && bits[at];
    }

    public void set(int at) {
        set(at, true);
    }

    public void set(int at, boolean on) {
        if (at >= bits.length) {
            if (!on) return;
            bits = Arrays.copyOf(bits, Math.max(at + 1, bits.length * 2));
        }
        bits[at] = on;
    }

    public void set(int from, int to) {
        for (int i = from; i < to; i++) set(i);
    }

    public void clear(int at) {
        set(at, false);
    }

    public void clear() {
        Arrays.fill(bits, false);
    }

    public void flip(int at) {
        set(at, !get(at));
    }

    public int nextSetBit(int from) {
        for (int i = from; i < bits.length; i++) if (bits[i]) return i;
        return -1;
    }

    public int nextClearBit(int from) {
        while (get(from)) from++;
        return from;
    }

    public int cardinality() {
        int count = 0;
        for (boolean each : bits) if (each) count++;
        return count;
    }

    public int length() {
        int end = bits.length;
        while (end > 0 && !bits[end - 1]) end--;
        return end;
    }

    public int size() {
        return bits.length;
    }

    public boolean isEmpty() {
        return length() == 0;
    }

    public void and(BitSet o) {
        for (int i = 0; i < bits.length; i++) bits[i] &= o.get(i);
    }

    public void or(BitSet o) {
        for (int i = 0; i < o.bits.length; i++) if (o.bits[i]) set(i);
    }

    public void andNot(BitSet o) {
        for (int i = 0; i < bits.length; i++) bits[i] &= !o.get(i);
    }

    public Object clone() {
        BitSet out = new BitSet(bits.length);
        out.or(this);
        return out;
    }

    public boolean equals(Object o) {
        if (!(o instanceof BitSet) || ((BitSet) o).length() != length()) return false;
        for (int i = 0; i < bits.length; i++) if (bits[i] != ((BitSet) o).get(i)) return false;
        return true;
    }

    public int hashCode() {
        return cardinality() * 31 + length();
    }

    public String toString() {
        ArrayList<Integer> on = new ArrayList<>();
        for (int i = nextSetBit(0); i >= 0; i = nextSetBit(i + 1)) on.add(i);
        return on.toString().replace('[', '{').replace(']', '}');
    }
}
