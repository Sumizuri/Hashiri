package java.security;

import java.security.spec.ECPublicKeySpec;
import java.security.spec.EncodedKeySpec;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.KeySpec;
import java.security.spec.RSAPublicKeySpec;

public class KeyFactory {
    private final String name;

    private KeyFactory(String name) {
        this.name = name;
    }

    public static KeyFactory getInstance(String name) throws NoSuchAlgorithmException {
        return new KeyFactory(name.toUpperCase());
    }

    public static KeyFactory getInstance(String name, String provider) throws NoSuchAlgorithmException {
        return getInstance(name);
    }

    static PublicKey open(String name, byte[] packed) {
        if (!name.equals("EC")) return new PlainKey.Open(name, packed);
        try {
            return new CurveKey(packed);
        } catch (IllegalArgumentException other) {
            return new PlainKey.Open(name, packed);
        }
    }

    // The system reads the key first, so a wrong one is found here and not later.
    private byte[] checked(byte[] packed, boolean open) throws InvalidKeySpecException {
        try {
            return Secret.run(open ? "readOpen" : "readHidden", name, packed);
        } catch (GeneralSecurityException wrong) {
            throw new InvalidKeySpecException(wrong);
        }
    }

    public final PublicKey generatePublic(KeySpec from) throws InvalidKeySpecException {
        if (from instanceof ECPublicKeySpec) {
            CurveKey made = CurveKey.of(((ECPublicKeySpec) from).getW(), ((ECPublicKeySpec) from).getParams());
            checked(made.getEncoded(), true);
            return made;
        }
        if (from instanceof RSAPublicKeySpec) {
            RSAPublicKeySpec numbers = (RSAPublicKeySpec) from;
            return new PlainKey.Open(name, Secret.sure("rsaOpen", name, numbers.getModulus().toByteArray(), numbers.getPublicExponent().toByteArray()));
        }
        if (from instanceof EncodedKeySpec) return open(name, checked(((EncodedKeySpec) from).getEncoded(), true));
        throw new InvalidKeySpecException("this kind of key is not known here");
    }

    public final PrivateKey generatePrivate(KeySpec from) throws InvalidKeySpecException {
        if (from instanceof EncodedKeySpec) return new PlainKey.Hidden(name, checked(((EncodedKeySpec) from).getEncoded(), false));
        throw new InvalidKeySpecException("this kind of key is not known here");
    }
}
