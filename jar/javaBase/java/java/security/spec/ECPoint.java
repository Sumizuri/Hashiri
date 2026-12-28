package java.security.spec;

import java.math.BigInteger;

public class ECPoint {
    private final BigInteger x;
    private final BigInteger y;

    public ECPoint(BigInteger x, BigInteger y) {
        this.x = x;
        this.y = y;
    }

    public BigInteger getAffineX() {
        return x;
    }

    public BigInteger getAffineY() {
        return y;
    }

    public boolean equals(Object o) {
        return o instanceof ECPoint && ((ECPoint) o).x.equals(x) && ((ECPoint) o).y.equals(y);
    }

    public int hashCode() {
        return x.hashCode() * 32 + y.hashCode();
    }
}
