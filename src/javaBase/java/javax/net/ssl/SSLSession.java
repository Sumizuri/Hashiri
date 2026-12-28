package javax.net.ssl;

public interface SSLSession {
    String getPeerHost();

    String getProtocol();

    String getCipherSuite();
}
