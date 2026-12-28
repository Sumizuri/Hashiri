package java.net;

import java.io.Closeable;

// Stands for a direct connection, which extensions do not get here.
public class Socket implements Closeable {
    public boolean isConnected() {
        return false;
    }

    public boolean isClosed() {
        return true;
    }

    public void close() {
    }
}
