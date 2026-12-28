package javax.crypto;

import java.security.GeneralSecurityException;
import java.security.NoSuchAlgorithmException;
import java.security.Secret;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.KeySpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

public class SecretKeyFactory {
    private final String name;

    private SecretKeyFactory(String name) {
        this.name = name;
    }

    public static final SecretKeyFactory getInstance(String name) throws NoSuchAlgorithmException {
        return new SecretKeyFactory(name);
    }

    public final String getAlgorithm() {
        return name;
    }

    public final SecretKey generateSecret(KeySpec from) throws InvalidKeySpecException {
        if (from instanceof SecretKeySpec) return (SecretKeySpec) from;
        if (!(from instanceof PBEKeySpec)) throw new InvalidKeySpecException("Invalid key spec");
        PBEKeySpec by = (PBEKeySpec) from;
        try {
            byte[] made = Secret.run("stretch", name, new String(by.getPassword()).getBytes(java.nio.charset.StandardCharsets.UTF_8), by.getSalt(), Secret.number(by.getIterationCount()), Secret.number(by.getKeyLength()));
            return new SecretKeySpec(made, name);
        } catch (GeneralSecurityException wrong) {
            throw new InvalidKeySpecException(wrong);
        }
    }
}
