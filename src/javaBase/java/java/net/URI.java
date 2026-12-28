package java.net;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class URI implements Comparable<URI> {
    private static final Pattern SHAPE = Pattern.compile("^(?:([^:/?#]+):)?(?://([^/?#]*))?([^?#]*)(?:\\?([^#]*))?(?:#(.*))?$");
    private final String text;
    private final String scheme;
    private final String authority;
    private final String path;
    private final String query;
    private final String fragment;

    public URI(String text) throws URISyntaxException {
        Matcher m = SHAPE.matcher(text);
        if (!m.matches() || text.indexOf(' ') >= 0) throw new URISyntaxException(text, "Illegal character in path");
        this.text = text;
        scheme = m.group(1);
        authority = m.group(2);
        path = m.group(3);
        query = m.group(4);
        fragment = m.group(5);
    }

    public static URI create(String text) {
        try {
            return new URI(text);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }

    // Puts one address on top of another, step by step as RFC 3986 says.
    static String join(URI base, URI to) {
        if (to.scheme != null) return to.text;
        String start = base.scheme == null ? "" : base.scheme + ":";
        if (to.authority != null) return start + to.text;
        start += base.authority == null ? "" : "//" + base.authority;
        String end = to.fragment == null ? "" : "#" + to.fragment;
        if (to.path.isEmpty()) {
            String query = to.query != null ? to.query : base.query;
            return start + base.path + (query == null ? "" : "?" + query) + end;
        }
        String path = to.path.startsWith("/") ? to.path : base.path.substring(0, base.path.lastIndexOf('/') + 1) + to.path;
        if (!path.startsWith("/") && base.authority != null) path = "/" + path;
        return start + tidy(path) + (to.query == null ? "" : "?" + to.query) + end;
    }

    static String tidy(String path) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        String[] parts = path.split("/", -1);
        for (int i = 0; i < parts.length; i++) {
            boolean last = i == parts.length - 1;
            if (parts[i].equals("..")) {
                if (out.size() > 1) out.remove(out.size() - 1);
                if (last) out.add("");
            } else if (parts[i].equals(".")) {
                if (last) out.add("");
            } else out.add(parts[i]);
        }
        return String.join("/", out);
    }

    public URI resolve(URI to) {
        return create(join(this, to));
    }

    public URI resolve(String to) {
        return resolve(create(to));
    }

    public URI normalize() {
        return create((scheme == null ? "" : scheme + ":") + (authority == null ? "" : "//" + authority) + tidy(path) + (query == null ? "" : "?" + query) + (fragment == null ? "" : "#" + fragment));
    }

    public URL toURL() throws MalformedURLException {
        return new URL(text);
    }

    private static String plain(String part) {
        return part == null || part.indexOf('%') < 0 ? part : URLDecoder.decode(part.replace("+", "%2B"));
    }

    public String getScheme() {
        return scheme;
    }

    public String getAuthority() {
        return authority;
    }

    public String getRawAuthority() {
        return authority;
    }

    public String getUserInfo() {
        return authority != null && authority.indexOf('@') >= 0 ? authority.substring(0, authority.lastIndexOf('@')) : null;
    }

    public String getHost() {
        if (authority == null || authority.isEmpty()) return null;
        String host = authority.substring(authority.lastIndexOf('@') + 1);
        int at = host.lastIndexOf(':');
        return at < 0 || host.endsWith("]") ? host : host.substring(0, at);
    }

    public int getPort() {
        if (authority == null || authority.endsWith("]")) return -1;
        int at = authority.lastIndexOf(':');
        return at < 0 || at == authority.length() - 1 ? -1 : Integer.parseInt(authority.substring(at + 1));
    }

    public String getPath() {
        return plain(path);
    }

    public String getRawPath() {
        return path;
    }

    public String getQuery() {
        return plain(query);
    }

    public String getRawQuery() {
        return query;
    }

    public String getFragment() {
        return plain(fragment);
    }

    public String getRawFragment() {
        return fragment;
    }

    public boolean isAbsolute() {
        return scheme != null;
    }

    public String toString() {
        return text;
    }

    public String toASCIIString() {
        return text;
    }

    public boolean equals(Object o) {
        return o instanceof URI && ((URI) o).text.equals(text);
    }

    public int hashCode() {
        return text.hashCode();
    }

    public int compareTo(URI o) {
        return text.compareTo(o.text);
    }

    public URI relativize(URI to) {
        if (!java.util.Objects.equals(getScheme(), to.getScheme()) || !java.util.Objects.equals(getRawAuthority(), to.getRawAuthority())) return to;
        String from = getRawPath();
        if (!to.getRawPath().equals(from)) {
            if (!from.endsWith("/")) from += "/";
            if (!to.getRawPath().startsWith(from)) return to;
        }
        String rest = to.getRawPath().substring(from.length());
        if (to.getRawQuery() != null) rest += "?" + to.getRawQuery();
        if (to.getRawFragment() != null) rest += "#" + to.getRawFragment();
        return create(rest);
    }
}
