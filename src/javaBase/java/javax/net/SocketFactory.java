package javax.net;

import java.io.IOException;
import java.net.Socket;

// Connections are made by the app, so nothing here opens one.
public abstract class SocketFactory {
    protected SocketFactory() {
    }

    public static SocketFactory getDefault() {
        return new SocketFactory() {
        };
    }

    public Socket createSocket() throws IOException {
        throw new IOException("extensions reach the network through requests here");
    }

    public Socket createSocket(String host, int port) throws IOException {
        return createSocket();
    }
}
