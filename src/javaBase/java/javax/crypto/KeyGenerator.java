package javax.crypto;

import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import javax.crypto.spec.SecretKeySpec;

public class KeyGenerator {
    private final String name;
    private int bits = 256;

    private KeyGenerator(String name) {
        this.name = name;
    }

    public static final KeyGenerator getInstance(String name) throws NoSuchAlgorithmException {
        return new KeyGenerator(name);
    }

    public final void init(int bits) {
        this.bits = bits;
    }

    public final void init(int bits, SecureRandom random) {
        this.bits = bits;
    }

    public final void init(SecureRandom random) {
    }

    public final SecretKey generateKey() {
        byte[] key = new byte[bits / 8];
        new SecureRandom().nextBytes(key);
        return new SecretKeySpec(key, name);
    }
}
