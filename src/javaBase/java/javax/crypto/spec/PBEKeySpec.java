package javax.crypto.spec;

import java.security.spec.KeySpec;

public class PBEKeySpec implements KeySpec {
    private final char[] password;
    private final byte[] salt;
    private final int rounds;
    private final int bits;

    public PBEKeySpec(char[] password) {
        this(password, null, 0, 0);
    }

    public PBEKeySpec(char[] password, byte[] salt, int rounds) {
        this(password, salt, rounds, 0);
    }

    public PBEKeySpec(char[] password, byte[] salt, int rounds, int bits) {
        this.password = password.clone();
        this.salt = salt;
        this.rounds = rounds;
        this.bits = bits;
    }

    public final char[] getPassword() {
        return password.clone();
    }

    public final byte[] getSalt() {
        return salt;
    }

    public final int getIterationCount() {
        return rounds;
    }

    public final int getKeyLength() {
        return bits;
    }

    public final void clearPassword() {
    }
}
