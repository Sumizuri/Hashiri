package java.security;

import java.io.ByteArrayOutputStream;

public class Signature {
    private final String name;
    private final ByteArrayOutputStream in = new ByteArrayOutputStream();
    private Key key;

    private Signature(String name) {
        this.name = name;
    }

    public static Signature getInstance(String name) throws NoSuchAlgorithmException {
        return new Signature(name);
    }

    public final void initSign(PrivateKey key) throws InvalidKeyException {
        this.key = key;
        in.reset();
    }

    public final void initVerify(PublicKey key) throws InvalidKeyException {
        this.key = key;
        in.reset();
    }

    public final void update(byte b) throws SignatureException {
        in.write(b);
    }

    public final void update(byte[] b) throws SignatureException {
        in.write(b, 0, b.length);
    }

    public final void update(byte[] b, int from, int count) throws SignatureException {
        in.write(b, from, count);
    }

    private byte[] run(String job, byte[] signed) throws SignatureException {
        byte[] text = in.toByteArray();
        in.reset();
        try {
            return Secret.run(job, name, key.getEncoded(), text, signed);
        } catch (GeneralSecurityException failed) {
            throw new SignatureException(failed);
        }
    }

    public final byte[] sign() throws SignatureException {
        return run("sign", null);
    }

    public final boolean verify(byte[] signed) throws SignatureException {
        return run("verify", signed)[0] == 1;
    }
}
