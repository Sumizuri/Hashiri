package java.security.spec;

public class X509EncodedKeySpec extends EncodedKeySpec {
    public X509EncodedKeySpec(byte[] packed) {
        super(packed);
    }

    public final String getFormat() {
        return "X.509";
    }
}
