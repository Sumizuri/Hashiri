package java.net;

public class InetSocketAddress extends SocketAddress {
    private final InetAddress address;
    private final String host;
    private final int port;

    public InetSocketAddress(InetAddress address, int port) {
        this.address = address;
        this.host = address.getHostName();
        this.port = port;
    }

    public InetSocketAddress(String host, int port) {
        InetAddress found = null;
        try {
            found = InetAddress.getByName(host);
        } catch (UnknownHostException unknown) {
            found = null;
        }
        this.address = found;
        this.host = host;
        this.port = port;
    }

    public static InetSocketAddress createUnresolved(String host, int port) {
        return new InetSocketAddress(host, port);
    }

    public InetAddress getAddress() {
        return address;
    }

    public String getHostName() {
        return host;
    }

    public String getHostString() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public boolean isUnresolved() {
        return address == null;
    }

    public String toString() {
        return host + ":" + port;
    }
}
