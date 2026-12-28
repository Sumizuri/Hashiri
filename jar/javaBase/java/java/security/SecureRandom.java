package java.security;

import java.util.Random;

public class SecureRandom extends Random {
    private byte[] ready = new byte[0];
    private int at;

    public SecureRandom() {
        super(0);
    }

    public SecureRandom(byte[] seed) {
        super(0);
    }

    public static SecureRandom getInstance(String name) throws NoSuchAlgorithmException {
        return new SecureRandom();
    }

    public static SecureRandom getInstanceStrong() throws NoSuchAlgorithmException {
        return new SecureRandom();
    }

    public String getAlgorithm() {
        return "NativePRNG";
    }

    public void setSeed(long seed) {
    }

    public void setSeed(byte[] seed) {
    }

    public byte[] generateSeed(int count) {
        return Secret.sure("random", "", Secret.number(count));
    }

    public void nextBytes(byte[] out) {
        System.arraycopy(generateSeed(out.length), 0, out, 0, out.length);
    }

    protected int next(int bits) {
        if (at + 4 > ready.length) {
            ready = generateSeed(256);
            at = 0;
        }
        int all = 0;
        for (int i = 0; i < 4; i++) all = all << 8 | ready[at++] & 255;
        return all >>> 32 - bits;
    }
}
