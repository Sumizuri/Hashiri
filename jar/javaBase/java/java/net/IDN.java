package java.net;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Web names with letters beyond a to z, written the way the network wants them.
public final class IDN {
    public static final int ALLOW_UNASSIGNED = 1;
    public static final int USE_STD3_ASCII_RULES = 2;

    private static final int Letters = 36;

    private IDN() {
    }

    public static String toASCII(String name) {
        return toASCII(name, 0);
    }

    public static String toASCII(String name, int flags) {
        List<String> out = new ArrayList<>();
        for (String part : name.replace('\u3002', '.').split("\\.", -1)) {
            out.add(isPlain(part) ? part : "xn--" + pack(part.toLowerCase(Locale.ROOT)));
        }
        return String.join(".", out);
    }

    public static String toUnicode(String name) {
        return toUnicode(name, 0);
    }

    public static String toUnicode(String name, int flags) {
        List<String> out = new ArrayList<>();
        for (String part : name.split("\\.", -1)) {
            out.add(part.toLowerCase(Locale.ROOT).startsWith("xn--") ? unpack(part.substring(4)) : part);
        }
        return String.join(".", out);
    }

    private static boolean isPlain(String text) {
        for (int i = 0; i < text.length(); i++) if (text.charAt(i) > 127) return false;
        return true;
    }

    // How the numbers bend to the size of the steps seen so far.
    private static int bend(int step, int count, boolean first) {
        int d = first ? step / 700 : step / 2;
        d += d / count;
        int k = 0;
        for (; d > 455; k += Letters) d /= 35;
        return k + 36 * d / (d + 38);
    }

    private static int edge(int k, int bias) {
        return k <= bias ? 1 : Math.min(k - bias, 26);
    }

    private static char digit(int d) {
        return (char) (d < 26 ? 'a' + d : '0' + d - 26);
    }

    private static String pack(String text) {
        List<Integer> codes = new ArrayList<>();
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); ) {
            int c = text.codePointAt(i);
            codes.add(c);
            if (c < 128) out.append((char) c);
            i += c > 65535 ? 2 : 1;
        }
        int plain = out.length();
        int done = plain;
        if (plain > 0) out.append('-');
        int n = 128;
        int step = 0;
        int bias = 72;
        while (done < codes.size()) {
            int next = Integer.MAX_VALUE;
            for (int c : codes) if (c >= n && c < next) next = c;
            step += (next - n) * (done + 1);
            n = next;
            for (int c : codes) {
                if (c < n) step++;
                if (c != n) continue;
                int q = step;
                for (int k = Letters; ; k += Letters) {
                    int t = edge(k, bias);
                    if (q < t) break;
                    out.append(digit(t + (q - t) % (Letters - t)));
                    q = (q - t) / (Letters - t);
                }
                out.append(digit(q));
                bias = bend(step, done + 1, done == plain);
                step = 0;
                done++;
            }
            step++;
            n++;
        }
        return out.toString();
    }

    private static String unpack(String text) {
        int cut = text.lastIndexOf('-');
        StringBuilder out = new StringBuilder(cut > 0 ? text.substring(0, cut) : "");
        List<Integer> codes = new ArrayList<>();
        for (int i = 0; i < out.length(); i++) codes.add((int) out.charAt(i));
        int n = 128;
        int at = 0;
        int bias = 72;
        for (int i = cut > 0 ? cut + 1 : 0; i < text.length(); ) {
            int before = at;
            int weight = 1;
            for (int k = Letters; i < text.length(); k += Letters) {
                char c = Character.toLowerCase(text.charAt(i++));
                int d = c >= 'a' && c <= 'z' ? c - 'a' : c >= '0' && c <= '9' ? c - '0' + 26 : 99;
                if (d == 99) throw new IllegalArgumentException("bad name");
                at += d * weight;
                int t = edge(k, bias);
                if (d < t) break;
                weight *= Letters - t;
            }
            bias = bend(at - before, codes.size() + 1, before == 0);
            n += at / (codes.size() + 1);
            at %= codes.size() + 1;
            codes.add(at++, n);
        }
        StringBuilder all = new StringBuilder();
        for (int c : codes) all.appendCodePoint(c);
        return all.toString();
    }
}
