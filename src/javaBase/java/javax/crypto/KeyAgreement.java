package javax.crypto;

import java.security.GeneralSecurityException;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import java.security.Secret;
import javax.crypto.spec.SecretKeySpec;

public class KeyAgreement {
    private final String name;
    private Key own;
    private Key other;

    private KeyAgreement(String name) {
        this.name = name;
    }

    public static final KeyAgreement getInstance(String name) throws NoSuchAlgorithmException {
        return new KeyAgreement(name);
    }

    public final void init(Key key) throws InvalidKeyException {
        own = key;
    }

    public final Key doPhase(Key key, boolean last) throws InvalidKeyException {
        other = key;
        return null;
    }

    public final byte[] generateSecret() {
        return Secret.sure("agree", name, own.getEncoded(), other.getEncoded());
    }

    public final SecretKey generateSecret(String kind) throws InvalidKeyException {
        return new SecretKeySpec(generateSecret(), kind);
    }
}
