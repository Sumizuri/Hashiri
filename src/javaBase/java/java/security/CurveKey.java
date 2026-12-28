package java.security;

import java.math.BigInteger;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.util.Arrays;

// A public key that is a point on a curve. The point stands at the end of the packed form.
final class CurveKey extends PlainKey implements ECPublicKey {
    private final ECParameterSpec curve;

    CurveKey(byte[] packed) {
        super("EC", "X.509", packed);
        curve = ECParameterSpec.ofPacked(packed);
    }

    static CurveKey of(ECPoint at, ECParameterSpec curve) {
        byte[] head = curve.head();
        int size = curve.size();
        byte[] out = Arrays.copyOf(head, head.length + size * 2);
        put(at.getAffineX(), out, head.length, size);
        put(at.getAffineY(), out, head.length + size, size);
        return new CurveKey(out);
    }

    private static void put(BigInteger from, byte[] to, int at, int size) {
        byte[] all = from.toByteArray();
        int count = Math.min(size, all.length);
        System.arraycopy(all, all.length - count, to, at + size - count, count);
    }

    public ECPoint getW() {
        byte[] all = getEncoded();
        int size = curve.size();
        BigInteger x = new BigInteger(1, Arrays.copyOfRange(all, all.length - size * 2, all.length - size));
        return new ECPoint(x, new BigInteger(1, Arrays.copyOfRange(all, all.length - size, all.length)));
    }

    public ECParameterSpec getParams() {
        return curve;
    }
}
