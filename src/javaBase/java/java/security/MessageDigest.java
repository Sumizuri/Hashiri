package java.security;

import java.io.ByteArrayOutputStream;

public class MessageDigest {
    private final String name;
    private final ByteArrayOutputStream in = new ByteArrayOutputStream();

    protected MessageDigest(String name) {
        this.name = name;
    }

    private static native byte[] digest(String name, byte[] bytes);

    public static MessageDigest getInstance(String name) throws NoSuchAlgorithmException {
        String known = name.toUpperCase();
        if (!known.equals("MD5") && !known.startsWith("SHA")) throw new NoSuchAlgorithmException(name + " MessageDigest not available");
        return new MessageDigest(known);
    }

    public void update(byte b) {
        in.write(b);
    }

    public void update(byte[] b) {
        in.write(b, 0, b.length);
    }

    public void update(byte[] b, int from, int count) {
        in.write(b, from, count);
    }

    public byte[] digest() {
        byte[] out = digest(name, in.toByteArray());
        in.reset();
        return out;
    }

    public byte[] digest(byte[] b) {
        update(b);
        return digest();
    }

    public void reset() {
        in.reset();
    }

    public final String getAlgorithm() {
        return name;
    }

    public static boolean isEqual(byte[] a, byte[] b) {
        return java.util.Arrays.equals(a, b);
    }

    public int getDigestLength() {
        return digest(name, new byte[0]).length;
    }

    public void update(java.nio.ByteBuffer from) {
        byte[] all = new byte[from.remaining()];
        from.get(all);
        update(all);
    }

    protected void engineUpdate(java.nio.ByteBuffer from) {
        byte[] rest = new byte[from.remaining()];
        from.get(rest);
        engineUpdate(rest, 0, rest.length);
    }

    protected void engineUpdate(byte[] b, int from, int count) {
        update(b, from, count);
    }

    public String toString() {
        return name + " Message Digest";
    }
}
