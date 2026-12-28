package javax.net.ssl;

import javax.net.SocketFactory;

public abstract class SSLSocketFactory extends SocketFactory {
    public static SocketFactory getDefault() {
        return new Plain();
    }

    static final class Plain extends SSLSocketFactory {
    }

    public String[] getDefaultCipherSuites() {
        return new String[0];
    }

    public String[] getSupportedCipherSuites() {
        return new String[0];
    }
}
