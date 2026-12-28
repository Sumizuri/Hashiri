package java.security.spec;

public class PKCS8EncodedKeySpec extends EncodedKeySpec {
    public PKCS8EncodedKeySpec(byte[] packed) {
        super(packed);
    }

    public final String getFormat() {
        return "PKCS#8";
    }
}
