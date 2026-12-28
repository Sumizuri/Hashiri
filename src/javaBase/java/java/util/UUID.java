package java.util;

public final class UUID implements Comparable<UUID> {
    private final long high;
    private final long low;

    public UUID(long high, long low) {
        this.high = high;
        this.low = low;
    }

    public static UUID randomUUID() {
        Random random = new Random();
        return new UUID(random.nextLong() & ~0xf000L | 0x4000L, random.nextLong() & 0x3fffffffffffffffL | 0x8000000000000000L);
    }

    public static UUID fromString(String text) {
        String[] p = text.split("-");
        if (p.length != 5) throw new IllegalArgumentException("Invalid UUID string: " + text);
        long high = Long.parseLong(p[0], 16) << 32 | Long.parseLong(p[1], 16) << 16 | Long.parseLong(p[2], 16);
        return new UUID(high, Long.parseLong(p[3], 16) << 48 | Long.parseLong(p[4], 16));
    }

    public long getMostSignificantBits() {
        return high;
    }

    public long getLeastSignificantBits() {
        return low;
    }

    private static String part(long bits, int digits) {
        String text = Long.toHexString(bits & (1L << digits * 4) - 1);
        return "0".repeat(digits - text.length()) + text;
    }

    public String toString() {
        return part(high >> 32, 8) + "-" + part(high >> 16, 4) + "-" + part(high, 4) + "-" + part(low >> 48, 4) + "-" + part(low, 12);
    }

    public int hashCode() {
        return Long.hashCode(high ^ low);
    }

    public boolean equals(Object o) {
        return o instanceof UUID && ((UUID) o).high == high && ((UUID) o).low == low;
    }

    public int compareTo(UUID o) {
        return high != o.high ? Long.compare(high, o.high) : Long.compare(low, o.low);
    }
}
