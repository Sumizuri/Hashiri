package java.net;

import java.io.IOException;
import java.util.List;

// The app decides how requests travel, so there is never a proxy to pick here.
public abstract class ProxySelector {
    private static final ProxySelector NONE = new ProxySelector() {
        public List<Proxy> select(URI to) {
            return List.of(Proxy.NO_PROXY);
        }

        public void connectFailed(URI to, SocketAddress at, IOException error) {
        }
    };

    public static ProxySelector getDefault() {
        return NONE;
    }

    public static void setDefault(ProxySelector selector) {
    }

    public abstract List<Proxy> select(URI to);

    public abstract void connectFailed(URI to, SocketAddress at, IOException error);
}
