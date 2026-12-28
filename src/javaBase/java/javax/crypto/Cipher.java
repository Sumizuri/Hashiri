package javax.crypto;

import java.io.ByteArrayOutputStream;
import java.security.GeneralSecurityException;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.Secret;
import java.security.spec.AlgorithmParameterSpec;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.SecretKeySpec;

// Collects what comes in and hands it to the system in one go at the end.
public class Cipher {
    public static final int ENCRYPT_MODE = 1;
    public static final int DECRYPT_MODE = 2;
    public static final int WRAP_MODE = 3;
    public static final int UNWRAP_MODE = 4;
    public static final int PUBLIC_KEY = 1;
    public static final int PRIVATE_KEY = 2;
    public static final int SECRET_KEY = 3;
    private final String name;
    private final String kind;
    private final String way;
    private final ByteArrayOutputStream in = new ByteArrayOutputStream();
    private final ByteArrayOutputStream beside = new ByteArrayOutputStream();
    private boolean hides;
    private Key key;
    private byte[] iv;
    private String more = "";

    private Cipher(String name) {
        this.name = name;
        String[] parts = name.toUpperCase().split("/");
        kind = parts[0].trim();
        way = parts.length > 1 ? parts[1].trim() : "ECB";
    }

    public static final Cipher getInstance(String name) throws NoSuchAlgorithmException, NoSuchPaddingException {
        try {
            Secret.run("knows", name);
        } catch (NoSuchAlgorithmException | NoSuchPaddingException wrong) {
            throw wrong;
        } catch (GeneralSecurityException wrong) {
            throw new NoSuchAlgorithmException(wrong);
        }
        return new Cipher(name);
    }

    public static final Cipher getInstance(String name, String provider) throws NoSuchAlgorithmException, NoSuchPaddingException {
        return getInstance(name);
    }

    public final String getAlgorithm() {
        return name;
    }

    public final int getBlockSize() {
        return kind.startsWith("AES") ? 16 : kind.startsWith("DES") || kind.equals("BLOWFISH") ? 8 : 0;
    }

    public final byte[] getIV() {
        return iv == null ? null : iv.clone();
    }

    public final void init(int mode, Key key) throws InvalidKeyException {
        try {
            init(mode, key, (AlgorithmParameterSpec) null);
        } catch (InvalidAlgorithmParameterException wrong) {
            throw new InvalidKeyException(wrong);
        }
    }

    public final void init(int mode, Key key, SecureRandom random) throws InvalidKeyException {
        init(mode, key);
    }

    public final void init(int mode, Key key, AlgorithmParameterSpec with, SecureRandom random) throws InvalidKeyException, InvalidAlgorithmParameterException {
        init(mode, key, with);
    }

    public final void init(int mode, Key key, AlgorithmParameterSpec with) throws InvalidKeyException, InvalidAlgorithmParameterException {
        if (key == null) throw new InvalidKeyException("No key given");
        int size = key.getEncoded().length;
        if (kind.equals("AES") && size != 16 && size != 24 && size != 32) throw new InvalidKeyException("Invalid AES key length: " + size + " bytes");
        this.key = key;
        hides = mode == ENCRYPT_MODE || mode == WRAP_MODE;
        more = "";
        iv = null;
        in.reset();
        beside.reset();
        if (with instanceof IvParameterSpec) iv = ((IvParameterSpec) with).getIV();
        else if (with instanceof GCMParameterSpec) {
            iv = ((GCMParameterSpec) with).getIV();
            more = "" + ((GCMParameterSpec) with).getTLen();
        } else if (with instanceof OAEPParameterSpec) more = ((OAEPParameterSpec) with).words();
        boolean chained = !way.equals("ECB") && getBlockSize() > 0;
        if (iv != null && chained && !way.equals("GCM") && iv.length != getBlockSize()) throw new InvalidAlgorithmParameterException("Wrong IV length: must be " + getBlockSize() + " bytes long");
        if (iv == null && chained) {
            if (!hides) throw new InvalidKeyException("Parameters missing");
            iv = new byte[way.equals("GCM") ? 12 : getBlockSize()];
            new SecureRandom().nextBytes(iv);
        }
    }

    public final void updateAAD(byte[] b) {
        beside.write(b, 0, b.length);
    }

    public final void updateAAD(byte[] b, int from, int count) {
        beside.write(b, from, count);
    }

    public final byte[] update(byte[] b) {
        return update(b, 0, b.length);
    }

    public final byte[] update(byte[] b, int from, int count) {
        in.write(b, from, count);
        return new byte[0];
    }

    public final int update(byte[] b, int from, int count, byte[] out) {
        in.write(b, from, count);
        return 0;
    }

    public final int update(byte[] b, int from, int count, byte[] out, int at) {
        in.write(b, from, count);
        return 0;
    }

    public final int getOutputSize(int count) {
        return in.size() + count + 32;
    }

    public final byte[] doFinal() throws IllegalBlockSizeException, BadPaddingException {
        if (key == null) throw new IllegalStateException("Cipher not initialized");
        byte[] all = in.toByteArray();
        in.reset();
        byte[] extra = beside.toByteArray();
        beside.reset();
        try {
            return Secret.run(hides ? "encrypt" : "decrypt", name, key.getEncoded(), iv, extra, more.getBytes(), all);
        } catch (IllegalBlockSizeException | BadPaddingException wrong) {
            throw wrong;
        } catch (GeneralSecurityException wrong) {
            throw new IllegalStateException(wrong);
        }
    }

    public final byte[] doFinal(byte[] b) throws IllegalBlockSizeException, BadPaddingException {
        return doFinal(b, 0, b.length);
    }

    public final byte[] doFinal(byte[] b, int from, int count) throws IllegalBlockSizeException, BadPaddingException {
        in.write(b, from, count);
        return doFinal();
    }

    public final int doFinal(byte[] out, int at) throws IllegalBlockSizeException, BadPaddingException, ShortBufferException {
        byte[] all = doFinal();
        if (out.length - at < all.length) throw new ShortBufferException("Output buffer too short");
        System.arraycopy(all, 0, out, at, all.length);
        return all.length;
    }

    public final int doFinal(byte[] b, int from, int count, byte[] out) throws IllegalBlockSizeException, BadPaddingException, ShortBufferException {
        return doFinal(b, from, count, out, 0);
    }

    public final int doFinal(byte[] b, int from, int count, byte[] out, int at) throws IllegalBlockSizeException, BadPaddingException, ShortBufferException {
        in.write(b, from, count);
        return doFinal(out, at);
    }

    public final byte[] wrap(Key inside) throws IllegalBlockSizeException, InvalidKeyException {
        try {
            return doFinal(inside.getEncoded());
        } catch (BadPaddingException wrong) {
            throw new InvalidKeyException(wrong);
        }
    }

    public final Key unwrap(byte[] wrapped, String inside, int what) throws InvalidKeyException {
        try {
            return new SecretKeySpec(doFinal(wrapped), inside);
        } catch (GeneralSecurityException wrong) {
            throw new InvalidKeyException(wrong);
        }
    }
}
