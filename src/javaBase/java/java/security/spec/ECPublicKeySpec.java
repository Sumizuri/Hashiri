package java.security.spec;

public class ECPublicKeySpec implements KeySpec {
    private final ECPoint at;
    private final ECParameterSpec curve;

    public ECPublicKeySpec(ECPoint at, ECParameterSpec curve) {
        this.at = at;
        this.curve = curve;
    }

    public ECPoint getW() {
        return at;
    }

    public ECParameterSpec getParams() {
        return curve;
    }
}
