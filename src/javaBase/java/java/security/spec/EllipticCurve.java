package java.security.spec;

import java.math.BigInteger;

public class EllipticCurve {
    private final ECField field;
    private final BigInteger a;
    private final BigInteger b;

    public EllipticCurve(ECField field, BigInteger a, BigInteger b) {
        this.field = field;
        this.a = a;
        this.b = b;
    }

    public ECField getField() {
        return field;
    }

    public BigInteger getA() {
        return a;
    }

    public BigInteger getB() {
        return b;
    }
}
