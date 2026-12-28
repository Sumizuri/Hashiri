package javax.crypto.spec;

import java.security.spec.AlgorithmParameterSpec;
import java.util.Arrays;

public class GCMParameterSpec implements AlgorithmParameterSpec {
    private final int bits;
    private final byte[] iv;

    public GCMParameterSpec(int bits, byte[] iv) {
        this(bits, iv, 0, iv.length);
    }

    public GCMParameterSpec(int bits, byte[] iv, int from, int count) {
        this.bits = bits;
        this.iv = Arrays.copyOfRange(iv, from, from + count);
    }

    public int getTLen() {
        return bits;
    }

    public byte[] getIV() {
        return iv.clone();
    }
}
