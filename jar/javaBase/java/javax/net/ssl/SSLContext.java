package javax.net.ssl;

import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

public class SSLContext {
    private final String name;

    private SSLContext(String name) {
        this.name = name;
    }

    public static SSLContext getInstance(String name) throws NoSuchAlgorithmException {
        return new SSLContext(name);
    }

    public static SSLContext getDefault() throws NoSuchAlgorithmException {
        return new SSLContext("Default");
    }

    public final String getProtocol() {
        return name;
    }

    public final void init(KeyManager[] keys, TrustManager[] trusted, SecureRandom random) throws KeyManagementException {
    }

    public final SSLSocketFactory getSocketFactory() {
        return new SSLSocketFactory.Plain();
    }
}
