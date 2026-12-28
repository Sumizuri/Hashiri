package java.net;

import java.util.Objects;

// An address the forgiving way: nothing is checked but the kind and the port, and odd letters stay as they are.
public final class URL {
    private static final java.util.List<String> KINDS = java.util.List.of("http", "https", "file", "ftp", "jar", "mailto");
    private final String protocol;
    private String authority;
    private String path;
    private String query;
    private String ref;

    public URL(String text) throws MalformedURLException {
        this(null, text);
    }

    public URL(URL base, String text) throws MalformedURLException {
        String left = text.trim();
        String kind = kindOf(left);
        if (kind != null) left = left.substring(kind.length() + 1);
        else if (base == null) throw new MalformedURLException("no protocol: " + text);
        protocol = kind == null ? base.protocol : kind.toLowerCase();
        if (!KINDS.contains(protocol)) throw new MalformedURLException("unknown protocol: " + protocol);
        // An address with the kind of its base but without a site still belongs to that base.
        boolean near = base != null && protocol.equals(base.protocol) && (kind == null || !left.startsWith("/"));
        int hash = left.indexOf('#');
        if (hash >= 0) {
            ref = left.substring(hash + 1);
            left = left.substring(0, hash);
        }
        if (near && left.isEmpty()) {
            authority = base.authority;
            path = base.path;
            query = base.query;
            if (hash < 0 && kind == null) ref = base.ref;
            return;
        }
        int mark = left.indexOf('?');
        if (mark >= 0) {
            query = left.substring(mark + 1);
            left = left.substring(0, mark);
        }
        if (left.startsWith("//")) {
            int end = left.indexOf('/', 2);
            authority = left.substring(2, end < 0 ? left.length() : end);
            path = end < 0 ? "" : URI.tidy(left.substring(end));
        } else {
            authority = near ? base.authority : null;
            String start = near && !left.startsWith("/") ? base.path.substring(0, base.path.lastIndexOf('/') + 1) : "";
            path = start + left;
            if (authority != null && !path.isEmpty() && !path.startsWith("/")) path = "/" + path;
            if (path.startsWith("/")) path = URI.tidy(path);
        }
        portOf(authority);
    }

    public URL(String protocol, String host, int port, String file) throws MalformedURLException {
        this.protocol = protocol.toLowerCase();
        if (!KINDS.contains(this.protocol)) throw new MalformedURLException("unknown protocol: " + protocol);
        authority = port < 0 ? host : host + ":" + port;
        int hash = file.indexOf('#');
        ref = hash < 0 ? null : file.substring(hash + 1);
        path = hash < 0 ? file : file.substring(0, hash);
        int mark = path.lastIndexOf('?');
        query = mark < 0 ? null : path.substring(mark + 1);
        path = mark < 0 ? path : path.substring(0, mark);
    }

    public URL(String protocol, String host, String file) throws MalformedURLException {
        this(protocol, host, -1, file);
    }

    // What comes before the first colon, when it can be the name of a kind.
    private static String kindOf(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == ':') return i == 0 ? null : text.substring(0, i);
            boolean letter = c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z';
            if (!letter && (i == 0 || !(c >= '0' && c <= '9' || c == '.' || c == '+' || c == '-'))) return null;
        }
        return null;
    }

    private static int portOf(String authority) throws MalformedURLException {
        if (authority == null) return -1;
        int at = authority.lastIndexOf(':');
        if (at < 0 || at == authority.length() - 1 || at < authority.lastIndexOf(']') || at < authority.lastIndexOf('@')) return -1;
        try {
            int port = Integer.parseInt(authority.substring(at + 1));
            if (port >= -1) return port;
        } catch (NumberFormatException e) {
            throw new MalformedURLException(e.getMessage());
        }
        throw new MalformedURLException("Invalid port number: " + authority.substring(at + 1));
    }

    public String getProtocol() {
        return protocol;
    }

    public String getHost() {
        if (authority == null) return "";
        String host = authority.substring(authority.lastIndexOf('@') + 1);
        int at = host.lastIndexOf(':');
        return at < 0 || host.endsWith("]") ? host : host.substring(0, at);
    }

    public int getPort() {
        try {
            return portOf(authority);
        } catch (MalformedURLException e) {
            return -1;
        }
    }

    public int getDefaultPort() {
        return switch (protocol) {
            case "http" -> 80;
            case "https" -> 443;
            case "ftp" -> 21;
            default -> -1;
        };
    }

    public String getPath() {
        return path;
    }

    public String getQuery() {
        return query;
    }

    public String getFile() {
        return query == null ? path : path + "?" + query;
    }

    public String getRef() {
        return ref;
    }

    public String getUserInfo() {
        return authority != null && authority.indexOf('@') >= 0 ? authority.substring(0, authority.lastIndexOf('@')) : null;
    }

    public String getAuthority() {
        return authority;
    }

    public URI toURI() throws URISyntaxException {
        return new URI(toString());
    }

    public String toExternalForm() {
        return protocol + ":" + (authority == null || authority.isEmpty() ? "" : "//" + authority) + getFile() + (ref == null ? "" : "#" + ref);
    }

    public String toString() {
        return toExternalForm();
    }

    private int realPort() {
        return getPort() < 0 ? getDefaultPort() : getPort();
    }

    public boolean equals(Object o) {
        return o instanceof URL other && protocol.equals(other.protocol) && getHost().equalsIgnoreCase(other.getHost())
            && realPort() == other.realPort() && getFile().equals(other.getFile()) && Objects.equals(ref, other.ref);
    }

    public int hashCode() {
        return Objects.hash(protocol, getHost().toLowerCase(), getFile(), ref);
    }

    // A file of the JAR the asking code came in.
    private static native java.io.InputStream packed(String name);

    public java.io.InputStream openStream() throws java.io.IOException {
        java.io.InputStream found = null;
        if (protocol.equals("jar")) found = packed(path.substring(path.indexOf("!/") + 2));
        else if (protocol.equals("file")) found = new java.io.FileInputStream(new java.io.File(path));
        if (found == null) throw new java.io.IOException("this address can only be read with a request: " + this);
        return found;
    }

    public URLConnection openConnection() throws java.io.IOException {
        return new URLConnection(this);
    }

    public URLConnection openConnection(Proxy proxy) throws java.io.IOException {
        return openConnection();
    }
}
