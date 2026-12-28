package java.util.zip;

public class CRC32 implements Checksum {
    private static final int[] TABLE = new int[256];
    private int value = -1;

    static {
        for (int i = 0; i < 256; i++) {
            int c = i;
            for (int k = 0; k < 8; k++) c = (c & 1) != 0 ? c >>> 1 ^ 0xedb88320 : c >>> 1;
            TABLE[i] = c;
        }
    }

    public void update(int b) {
        value = TABLE[(value ^ b) & 255] ^ value >>> 8;
    }

    public void update(byte[] b, int from, int count) {
        for (int i = 0; i < count; i++) update(b[from + i]);
    }

    public void update(byte[] b) {
        update(b, 0, b.length);
    }

    public long getValue() {
        return ~value & 0xffffffffL;
    }

    public void reset() {
        value = -1;
    }
}
