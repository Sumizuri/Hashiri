package java.net;

public class InetAddress {
    private final String name;
    private final byte[] parts;

    private InetAddress(String name, byte[] parts) {
        this.name = name;
        this.parts = parts;
    }

    // Names are looked up by the app when it sends a request. Only written out numbers are known before that.
    public static InetAddress getByName(String name) throws UnknownHostException {
        if (name == null || name.isEmpty() || name.equals("localhost")) return new InetAddress("localhost", new byte[] {127, 0, 0, 1});
        String[] parts = name.split("\\.");
        if (parts.length != 4) return new InetAddress(name, null);
        byte[] out = new byte[4];
        for (int i = 0; i < 4; i++) {
            try {
                int each = Integer.parseInt(parts[i]);
                if (each < 0 || each > 255) return new InetAddress(name, null);
                out[i] = (byte) each;
            } catch (NumberFormatException word) {
                return new InetAddress(name, null);
            }
        }
        return new InetAddress(name, out);
    }

    public static InetAddress[] getAllByName(String name) throws UnknownHostException {
        return new InetAddress[] {getByName(name)};
    }

    public static InetAddress getByAddress(String name, byte[] parts) {
        return new InetAddress(name, parts);
    }

    public static InetAddress getByAddress(byte[] parts) {
        return new InetAddress(text(parts), parts);
    }

    public static InetAddress getLoopbackAddress() {
        return new InetAddress("localhost", new byte[] {127, 0, 0, 1});
    }

    private static String text(byte[] parts) {
        StringBuilder out = new StringBuilder();
        for (byte each : parts) out.append(out.length() == 0 ? "" : ".").append(each & 255);
        return out.toString();
    }

    public String getHostName() {
        return name;
    }

    public String getCanonicalHostName() {
        return name;
    }

    public byte[] getAddress() {
        return parts;
    }

    public String getHostAddress() {
        return parts == null ? name : text(parts);
    }

    public boolean isLoopbackAddress() {
        return parts != null && parts[0] == 127;
    }

    public String toString() {
        return name + "/" + getHostAddress();
    }

    public boolean equals(Object o) {
        return o instanceof InetAddress && ((InetAddress) o).getHostAddress().equals(getHostAddress());
    }

    public int hashCode() {
        return getHostAddress().hashCode();
    }
}
