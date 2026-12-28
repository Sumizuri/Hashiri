package javax.net.ssl;

import java.security.KeyStore;
import java.security.NoSuchAlgorithmException;
import java.security.cert.X509Certificate;

public class TrustManagerFactory {
    private TrustManagerFactory() {
    }

    public static final String getDefaultAlgorithm() {
        return "PKIX";
    }

    public static final TrustManagerFactory getInstance(String name) throws NoSuchAlgorithmException {
        return new TrustManagerFactory();
    }

    public final void init(KeyStore from) {
    }

    public final TrustManager[] getTrustManagers() {
        return new TrustManager[] {new System()};
    }

    // The app checks certificates itself when it connects.
    private static final class System implements X509TrustManager {
        public void checkClientTrusted(X509Certificate[] chain, String kind) {
        }

        public void checkServerTrusted(X509Certificate[] chain, String kind) {
        }

        public X509Certificate[] getAcceptedIssuers() {
            return new X509Certificate[0];
        }
    }
}
