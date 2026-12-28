package java.security;

import java.util.Arrays;

// A key in the packed form every system reads.
class PlainKey implements Key {
    private final String kind;
    private final String form;
    private final byte[] packed;

    PlainKey(String kind, String form, byte[] packed) {
        this.kind = kind;
        this.form = form;
        this.packed = packed;
    }

    static final class Open extends PlainKey implements PublicKey {
        Open(String kind, byte[] packed) {
            super(kind, "X.509", packed);
        }
    }

    static final class Hidden extends PlainKey implements PrivateKey {
        Hidden(String kind, byte[] packed) {
            super(kind, "PKCS#8", packed);
        }
    }

    public String getAlgorithm() {
        return kind;
    }

    public String getFormat() {
        return form;
    }

    public byte[] getEncoded() {
        return packed.clone();
    }

    public boolean equals(Object o) {
        return o instanceof Key && Arrays.equals(((Key) o).getEncoded(), packed);
    }

    public int hashCode() {
        return Arrays.hashCode(packed);
    }
}
