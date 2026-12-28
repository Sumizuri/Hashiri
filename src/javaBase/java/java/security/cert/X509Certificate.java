package java.security.cert;

public abstract class X509Certificate extends Certificate {
    protected X509Certificate() {
        super("X.509");
    }

    public abstract byte[] getExtensionValue(String id);
}
