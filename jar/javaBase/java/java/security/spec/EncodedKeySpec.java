package java.security.spec;

public abstract class EncodedKeySpec implements KeySpec {
    private final byte[] packed;

    public EncodedKeySpec(byte[] packed) {
        this.packed = packed.clone();
    }

    public byte[] getEncoded() {
        return packed.clone();
    }

    public abstract String getFormat();
}
