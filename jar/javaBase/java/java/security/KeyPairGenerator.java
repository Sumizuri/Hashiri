package java.security;

import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.ECGenParameterSpec;
import java.util.Arrays;

public class KeyPairGenerator {
    private final String name;
    private String size;

    private KeyPairGenerator(String name) {
        this.name = name;
        this.size = name.equals("RSA") ? "2048" : "secp256r1";
    }

    public static KeyPairGenerator getInstance(String name) throws NoSuchAlgorithmException {
        return new KeyPairGenerator(name.toUpperCase());
    }

    public static KeyPairGenerator getInstance(String name, String provider) throws NoSuchAlgorithmException {
        return getInstance(name);
    }

    public String getAlgorithm() {
        return name;
    }

    public void initialize(int bits) {
        size = name.equals("EC") ? "secp" + bits + "r1" : "" + bits;
    }

    public void initialize(int bits, SecureRandom random) {
        initialize(bits);
    }

    public void initialize(AlgorithmParameterSpec from) throws InvalidAlgorithmParameterException {
        if (from instanceof ECGenParameterSpec) size = ((ECGenParameterSpec) from).getName();
    }

    public void initialize(AlgorithmParameterSpec from, SecureRandom random) throws InvalidAlgorithmParameterException {
        initialize(from);
    }

    public KeyPair generateKeyPair() {
        byte[] both = Secret.sure("pair", name, size.getBytes());
        int first = (both[0] & 255) << 8 | both[1] & 255;
        return new KeyPair(KeyFactory.open(name, Arrays.copyOfRange(both, 2, 2 + first)), new PlainKey.Hidden(name, Arrays.copyOfRange(both, 2 + first, both.length)));
    }

    public final KeyPair genKeyPair() {
        return generateKeyPair();
    }
}
