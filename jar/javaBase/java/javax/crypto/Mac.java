package javax.crypto;

import java.io.ByteArrayOutputStream;
import java.security.GeneralSecurityException;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import java.security.Secret;
import java.security.spec.AlgorithmParameterSpec;

public class Mac {
    private final String name;
    private final ByteArrayOutputStream in = new ByteArrayOutputStream();
    private byte[] key;

    private Mac(String name) {
        this.name = name;
    }

    public static final Mac getInstance(String name) throws NoSuchAlgorithmException {
        try {
            Secret.run("knowsMac", name);
        } catch (NoSuchAlgorithmException wrong) {
            throw wrong;
        } catch (GeneralSecurityException wrong) {
            throw new NoSuchAlgorithmException(wrong);
        }
        return new Mac(name);
    }

    public final String getAlgorithm() {
        return name;
    }

    public final int getMacLength() {
        return Secret.sure("mac", name, new byte[1], new byte[0]).length;
    }

    public final void init(Key key) throws InvalidKeyException {
        if (key == null) throw new InvalidKeyException("No key given");
        this.key = key.getEncoded();
        in.reset();
    }

    public final void init(Key key, AlgorithmParameterSpec with) throws InvalidKeyException, InvalidAlgorithmParameterException {
        init(key);
    }

    public final void update(byte b) {
        in.write(b);
    }

    public final void update(byte[] b) {
        if (b != null) in.write(b, 0, b.length);
    }

    public final void update(byte[] b, int from, int count) {
        in.write(b, from, count);
    }

    public final byte[] doFinal() {
        if (key == null) throw new IllegalStateException("MAC not initialized");
        byte[] all = in.toByteArray();
        in.reset();
        return Secret.sure("mac", name, key, all);
    }

    public final byte[] doFinal(byte[] b) {
        update(b);
        return doFinal();
    }

    public final void doFinal(byte[] out, int at) {
        byte[] all = doFinal();
        System.arraycopy(all, 0, out, at, all.length);
    }

    public final void reset() {
        in.reset();
    }
}
