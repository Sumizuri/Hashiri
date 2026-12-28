package java.text;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;

// Puts words in the order a person expects: signs, digits, letters, then accents, then small before big letters.
public class Collator implements Comparator<Object>, Cloneable {
    public static final int PRIMARY = 0;
    public static final int SECONDARY = 1;
    public static final int TERTIARY = 2;
    public static final int IDENTICAL = 3;
    public static final int NO_DECOMPOSITION = 0;
    public static final int CANONICAL_DECOMPOSITION = 1;
    public static final int FULL_DECOMPOSITION = 2;
    private static final String SIGNS = "\t\n\u000b\f\r \u00a0_-,;:!?.'\"()[]{}@*/\\&#%`^+<=>|~$";
    private static final HashMap<String, int[][]> READ = new HashMap<>();
    private int strength = TERTIARY;
    private int decomposition = CANONICAL_DECOMPOSITION;

    protected Collator() {
    }

    public static Collator getInstance() {
        return new Collator();
    }

    public static Collator getInstance(Locale locale) {
        return new Collator();
    }

    private static boolean isMark(char c) {
        return c >= 0x300 && c < 0x370 || c >= 0x1ab0 && c < 0x1b00 || c >= 0x1dc0 && c < 0x1e00 || c >= 0x20d0 && c < 0x2100;
    }

    // For each letter its place in the order, its accents and whether it is a big one.
    private static int[][] read(String text) {
        int[][] known = READ.get(text);
        if (known != null) return known;
        String plain = Normalizer.normalize(text, Normalizer.Form.NFD).replace("\u00df", "ss").replace("\u00e6", "ae").replace("\u00c6", "AE").replace("\u0153", "oe").replace("\u0152", "OE");
        int[][] out = new int[3][plain.length()];
        int n = 0;
        for (int i = 0; i < plain.length(); i++) {
            char c = plain.charAt(i);
            if (isMark(c) && n > 0) {
                out[1][n - 1] = out[1][n - 1] * 131 + c;
                continue;
            }
            if (c < ' ' && SIGNS.indexOf(c) < 0 || c == 0x200b || c == 0xfeff) continue;
            char small = Character.toLowerCase(c);
            int sign = SIGNS.indexOf(c);
            out[0][n] = sign >= 0 ? sign + 1 : Character.isLetter(c) ? 0x20000 + small : Character.isDigit(c) ? 0x10000 + Character.digit(c, 10) : 0x100 + small;
            out[2][n] = c == small ? 0 : 1;
            n++;
        }
        for (int i = 0; i < 3; i++) out[i] = java.util.Arrays.copyOf(out[i], n);
        if (READ.size() > 5000) READ.clear();
        READ.put(text, out);
        return out;
    }

    private static int order(int[] a, int[] b) {
        int n = Math.min(a.length, b.length);
        for (int i = 0; i < n; i++) if (a[i] != b[i]) return a[i] < b[i] ? -1 : 1;
        return Integer.compare(a.length, b.length);
    }

    public int compare(String a, String b) {
        if (a.equals(b)) return 0;
        int[][] x = read(a);
        int[][] y = read(b);
        for (int level = 0; level <= Math.min(strength, TERTIARY); level++) {
            int side = order(x[level], y[level]);
            if (side != 0) return side;
        }
        return strength == IDENTICAL ? Integer.signum(a.compareTo(b)) : 0;
    }

    public int compare(Object a, Object b) {
        return compare((String) a, (String) b);
    }

    public boolean equals(String a, String b) {
        return compare(a, b) == 0;
    }

    public CollationKey getCollationKey(String text) {
        return new CollationKey(this, text);
    }

    public void setStrength(int strength) {
        this.strength = strength;
    }

    public int getStrength() {
        return strength;
    }

    public void setDecomposition(int decomposition) {
        this.decomposition = decomposition;
    }

    public int getDecomposition() {
        return decomposition;
    }

    public Object clone() {
        Collator out = new Collator();
        out.strength = strength;
        out.decomposition = decomposition;
        return out;
    }
}
