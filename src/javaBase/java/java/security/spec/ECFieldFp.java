package java.security.spec;

import java.math.BigInteger;

public class ECFieldFp implements ECField {
    private final BigInteger p;

    public ECFieldFp(BigInteger p) {
        this.p = p;
    }

    public int getFieldSize() {
        return p.bitLength();
    }

    public BigInteger getP() {
        return p;
    }
}
