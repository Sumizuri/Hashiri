package java.security.cert;

import java.security.PublicKey;

public abstract class Certificate {
    private final String kind;

    protected Certificate(String kind) {
        this.kind = kind;
    }

    public final String getType() {
        return kind;
    }

    public abstract byte[] getEncoded() throws CertificateEncodingException;

    public abstract PublicKey getPublicKey();
}
