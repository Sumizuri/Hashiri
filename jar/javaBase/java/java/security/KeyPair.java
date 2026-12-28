package java.security;

public final class KeyPair {
    private final PublicKey open;
    private final PrivateKey hidden;

    public KeyPair(PublicKey open, PrivateKey hidden) {
        this.open = open;
        this.hidden = hidden;
    }

    public PublicKey getPublic() {
        return open;
    }

    public PrivateKey getPrivate() {
        return hidden;
    }
}
