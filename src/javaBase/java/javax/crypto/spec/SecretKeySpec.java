package javax.crypto.spec;

import java.security.spec.KeySpec;
import java.util.Arrays;
import javax.crypto.SecretKey;

public class SecretKeySpec implements KeySpec, SecretKey {
    private final byte[] key;
    private final String name;

    public SecretKeySpec(byte[] key, String name) {
        this(key, 0, key.length, name);
    }

    public SecretKeySpec(byte[] key, int from, int count, String name) {
        if (key.length == 0) throw new IllegalArgumentException("Empty key");
        this.key = Arrays.copyOfRange(key, from, from + count);
        this.name = name;
    }

    public String getAlgorithm() {
        return name;
    }

    public String getFormat() {
        return "RAW";
    }

    public byte[] getEncoded() {
        return key.clone();
    }

    public boolean equals(Object o) {
        return o instanceof SecretKey && Arrays.equals(((SecretKey) o).getEncoded(), key) && ((SecretKey) o).getAlgorithm().equalsIgnoreCase(name);
    }

    public int hashCode() {
        return Arrays.hashCode(key);
    }
}
