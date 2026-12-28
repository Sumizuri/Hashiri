package java.util;

public class Random {
    private long seed;

    public Random() {
        this(System.nanoTime());
    }

    public Random(long seed) {
        setSeed(seed);
    }

    public void setSeed(long seed) {
        this.seed = (seed ^ 0x5DEECE66DL) & ((1L << 48) - 1);
    }

    protected int next(int bits) {
        seed = (seed * 0x5DEECE66DL + 0xBL) & ((1L << 48) - 1);
        return (int) (seed >>> (48 - bits));
    }

    public int nextInt() {
        return next(32);
    }

    public int nextInt(int bound) {
        if (bound <= 0) throw new IllegalArgumentException("bound must be positive");
        int r = next(31);
        int m = bound - 1;
        if ((bound & m) == 0) return (int) ((bound * (long) r) >> 31);
        for (int u = r; u - (r = u % bound) + m < 0; u = next(31)) {
        }
        return r;
    }

    public int nextInt(int from, int until) {
        if (from >= until) throw new IllegalArgumentException("bound must be greater than origin");
        int size = until - from;
        if (size > 0) return from + nextInt(size);
        int r = nextInt();
        while (r < from || r >= until) r = nextInt();
        return r;
    }

    public long nextLong(long bound) {
        return nextLong(0, bound);
    }

    public long nextLong(long from, long until) {
        if (from >= until) throw new IllegalArgumentException("bound must be greater than origin");
        long size = until - from;
        long r = nextLong();
        if (size > 0) {
            for (long u = r >>> 1; u + size - 1 - (r = u % size) < 0; u = nextLong() >>> 1) {
            }
            return from + r;
        }
        while (r < from || r >= until) r = nextLong();
        return r;
    }

    public double nextDouble(double bound) {
        return nextDouble() * bound;
    }

    public double nextDouble(double from, double until) {
        return from + nextDouble() * (until - from);
    }

    public long nextLong() {
        return ((long) next(32) << 32) + next(32);
    }

    public boolean nextBoolean() {
        return next(1) != 0;
    }

    public double nextDouble() {
        return (((long) next(26) << 27) + next(27)) * 0x1.0p-53;
    }

    public float nextFloat() {
        return next(24) / (float) (1 << 24);
    }

    public void nextBytes(byte[] bytes) {
        for (int i = 0; i < bytes.length;) {
            for (int r = nextInt(), n = Math.min(bytes.length - i, 4); n-- > 0; r >>= 8) bytes[i++] = (byte) r;
        }
    }
}
