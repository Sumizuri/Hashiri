package javax.crypto.spec;

import java.security.spec.AlgorithmParameterSpec;
import java.util.Arrays;

public class IvParameterSpec implements AlgorithmParameterSpec {
    private final byte[] iv;

    public IvParameterSpec(byte[] iv) {
        this(iv, 0, iv.length);
    }

    public IvParameterSpec(byte[] iv, int from, int count) {
        this.iv = Arrays.copyOfRange(iv, from, from + count);
    }

    public byte[] getIV() {
        return iv.clone();
    }
}
