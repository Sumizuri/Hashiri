package java.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

// Names and values, and the text form they are kept in.
public class Properties extends HashMap<Object, Object> {
    public Object setProperty(String key, String value) {
        return put(key, value);
    }

    public String getProperty(String key) {
        return (String) get(key);
    }

    public String getProperty(String key, String other) {
        String found = getProperty(key);
        return found == null ? other : found;
    }

    public Set<String> stringPropertyNames() {
        HashSet<String> names = new HashSet<>();
        for (Object key : keySet()) names.add((String) key);
        return names;
    }

    public void load(InputStream in) throws IOException {
        load(new InputStreamReader(in, StandardCharsets.UTF_8));
    }

    public void load(Reader in) throws IOException {
        StringBuilder all = new StringBuilder();
        char[] piece = new char[4096];
        for (int n = in.read(piece); n > 0; n = in.read(piece)) all.append(piece, 0, n);
        String line = "";
        for (String next : all.toString().replace("\r\n", "\n").replace('\r', '\n').split("\n")) {
            String part = next.stripLeading();
            if (line.isEmpty() && (part.isEmpty() || part.charAt(0) == '#' || part.charAt(0) == '!')) continue;
            int slashes = 0;
            while (slashes < part.length() && part.charAt(part.length() - 1 - slashes) == '\\') slashes++;
            if (slashes % 2 == 1) {
                line += part.substring(0, part.length() - 1);
                continue;
            }
            read(line + part);
            line = "";
        }
        if (!line.isEmpty()) read(line);
    }

    private void read(String line) {
        int at = 0;
        while (at < line.length() && " \t=:".indexOf(line.charAt(at)) < 0) at += line.charAt(at) == '\\' ? 2 : 1;
        at = Math.min(at, line.length());
        int from = at;
        while (from < line.length() && " \t".indexOf(line.charAt(from)) >= 0) from++;
        if (from < line.length() && "=:".indexOf(line.charAt(from)) >= 0) from++;
        while (from < line.length() && " \t".indexOf(line.charAt(from)) >= 0) from++;
        put(plain(line.substring(0, at)), plain(line.substring(from)));
    }

    // Takes the backslashes out.
    private static String plain(String text) {
        if (text.indexOf('\\') < 0) return text;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c != '\\' || i + 1 == text.length()) {
                out.append(c);
                continue;
            }
            c = text.charAt(++i);
            switch (c) {
                case 'n': out.append('\n'); break;
                case 't': out.append('\t'); break;
                case 'r': out.append('\r'); break;
                case 'f': out.append('\f'); break;
                case 'u':
                    out.append((char) Integer.parseInt(text.substring(i + 1, i + 5), 16));
                    i += 4;
                    break;
                default: out.append(c);
            }
        }
        return out.toString();
    }
}
