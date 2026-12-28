package java.security.spec;

import java.math.BigInteger;
import java.util.Arrays;

// The numbers of a curve. The three curves of the web are known by name.
public class ECParameterSpec implements AlgorithmParameterSpec {
    private static final String[][] KNOWN = {
        {"secp256r1 P-256 prime256v1", "3059301306072a8648ce3d020106082a8648ce3d03010703420004",
            "ffffffff00000001000000000000000000000000ffffffffffffffffffffffff",
            "5ac635d8aa3a93e7b3ebbd55769886bc651d06b0cc53b0f63bce3c3e27d2604b",
            "6b17d1f2e12c4247f8bce6e563a440f277037d812deb33a0f4a13945d898c296",
            "4fe342e2fe1a7f9b8ee7eb4a7c0f9e162bce33576b315ececbb6406837bf51f5",
            "ffffffff00000000ffffffffffffffffbce6faada7179e84f3b9cac2fc632551"},
        {"secp384r1 P-384", "3076301006072a8648ce3d020106052b8104002203620004",
            "fffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffeffffffff0000000000000000ffffffff",
            "b3312fa7e23ee7e4988e056be3f82d19181d9c6efe8141120314088f5013875ac656398d8a2ed19d2a85c8edd3ec2aef",
            "aa87ca22be8b05378eb1c71ef320ad746e1d3b628ba79b9859f741e082542a385502f25dbf55296c3a545e3872760ab7",
            "3617de4a96262c6f5d9e98bf9292dc29f8f41dbd289a147ce9da3113b5f0b8c00a60b1ce1d7e819d7a431d7c90ea0e5f",
            "ffffffffffffffffffffffffffffffffffffffffffffffffc7634d81f4372ddf581a0db248b0a77aecec196accc52973"},
        {"secp521r1 P-521", "30819b301006072a8648ce3d020106052b810400230381860004",
            "01ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff",
            "0051953eb9618e1c9a1f929a21a0b68540eea2da725b99b315f3b8b489918ef109e156193951ec7e937b1652c0bd3bb1bf073573df883d2c34f1ef451fd46b503f00",
            "00c6858e06b70404e9cd9e3ecb662395b4429c648139053fb521f828af606b4d3dbaa14b5e77efe75928fe1dc127a2ffa8de3348b3c1856a429bf97e7e31c2e5bd66",
            "011839296a789a3bc0045c8a5fb42c7d1bd998f54449579b446817afbd17273e662c97ee72995ef42640c550b9013fad0761353c7086a272c24088be94769fd16650",
            "01fffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffa51868783bf2f966b7fcc0148f709a5d03bb5c9b8899c47aebb6fb71e91386409"},
    };
    private final EllipticCurve curve;
    private final ECPoint start;
    private final BigInteger order;
    private byte[] head;

    public ECParameterSpec(EllipticCurve curve, ECPoint start, BigInteger order, int cofactor) {
        this.curve = curve;
        this.start = start;
        this.order = order;
    }

    private static ECParameterSpec of(String[] from) {
        BigInteger p = number(from[2]);
        EllipticCurve curve = new EllipticCurve(new ECFieldFp(p), p.subtract(BigInteger.valueOf(3)), number(from[3]));
        ECParameterSpec out = new ECParameterSpec(curve, new ECPoint(number(from[4]), number(from[5])), number(from[6]), 1);
        out.head = Arrays.copyOfRange(number("01" + from[1]).toByteArray(), 1, from[1].length() / 2 + 1);
        return out;
    }

    private static BigInteger number(String hex) {
        return new BigInteger(hex, 16);
    }

    public static ECParameterSpec named(String name) {
        for (String[] each : KNOWN) if ((" " + each[0] + " ").contains(" " + name + " ")) return of(each);
        return null;
    }

    public static ECParameterSpec ofPacked(byte[] packed) {
        for (String[] each : KNOWN) {
            ECParameterSpec made = of(each);
            if (packed.length == made.head.length + made.size() * 2 && Arrays.equals(Arrays.copyOf(packed, made.head.length), made.head)) return made;
        }
        throw new IllegalArgumentException("this curve is not known here");
    }

    // The bytes that stand before the point in a packed key.
    public byte[] head() {
        if (head != null) return head;
        for (String[] each : KNOWN) if (of(each).order.equals(order)) return of(each).head;
        throw new IllegalArgumentException("this curve is not known here");
    }

    public int size() {
        return (curve.getField().getFieldSize() + 7) / 8;
    }

    public EllipticCurve getCurve() {
        return curve;
    }

    public ECPoint getGenerator() {
        return start;
    }

    public BigInteger getOrder() {
        return order;
    }

    public int getCofactor() {
        return 1;
    }
}
