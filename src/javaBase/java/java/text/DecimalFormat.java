package java.text;

import java.math.BigDecimal;
import java.math.RoundingMode;

// Writes numbers by a pattern such as "#,##0.00".
public class DecimalFormat extends NumberFormat {
    private DecimalFormatSymbols symbols;
    private RoundingMode rounding = RoundingMode.HALF_EVEN;
    private String pattern;
    private String before = "";
    private String after = "";
    private String minusBefore;
    private String minusAfter;
    private int leastWhole;
    private int leastParts;
    private int mostParts;
    private int group;
    private int by = 1;

    public DecimalFormat() {
        this("#,##0.###");
    }

    public DecimalFormat(String pattern) {
        this(pattern, new DecimalFormatSymbols());
    }

    public DecimalFormat(String pattern, DecimalFormatSymbols symbols) {
        this.symbols = symbols;
        applyPattern(pattern);
    }

    public void applyPattern(String pattern) {
        this.pattern = pattern;
        String[] sides = new String[] {pattern, null};
        boolean quoted = false;
        for (int i = 0; i < pattern.length(); i++) {
            if (pattern.charAt(i) == '\'') quoted = !quoted;
            else if (pattern.charAt(i) == ';' && !quoted) {
                sides = new String[] {pattern.substring(0, i), pattern.substring(i + 1)};
                break;
            }
        }
        leastWhole = leastParts = mostParts = group = 0;
        by = 1;
        String[] words = words(sides[0], true);
        before = words[0];
        after = words[1];
        String[] minus = sides[1] == null ? null : words(sides[1], false);
        minusBefore = minus == null ? null : minus[0];
        minusAfter = minus == null ? null : minus[1];
    }

    // The words around the number, and on the way what the number itself looks like.
    private String[] words(String text, boolean number) {
        StringBuilder[] out = {new StringBuilder(), new StringBuilder()};
        int side = 0;
        boolean quoted = false;
        boolean parts = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\'') {
                if (i + 1 < text.length() && text.charAt(i + 1) == '\'') out[side].append(text.charAt(i++));
                else quoted = !quoted;
            } else if (!quoted && "#0,.".indexOf(c) >= 0) {
                side = 1;
                if (!number) continue;
                if (c == '.') parts = true;
                else if (c == ',') group = 1;
                else if (parts) {
                    mostParts++;
                    if (c == '0') leastParts = mostParts;
                } else {
                    if (group > 0) group++;
                    if (c == '0') leastWhole++;
                }
            } else {
                if (!quoted && number && c == '%') by = 100;
                if (!quoted && number && c == '\u2030') by = 1000;
                out[side].append(c);
            }
        }
        if (number && group > 0) group--;
        // A sign for a digit before the point always shows one there, unless the rest asks for digits.
        if (number && leastWhole == 0 && leastParts == 0 && parts && text.contains("#.")) leastWhole = 1;
        return new String[] {out[0].toString(), out[1].toString()};
    }

    String write(BigDecimal value) {
        BigDecimal all = value.multiply(BigDecimal.valueOf(by)).setScale(mostParts, rounding);
        return write(all.toPlainString().replace("-", ""), value.signum() < 0);
    }

    private String write(String digits, boolean minus) {
        int point = digits.indexOf('.');
        String whole = point < 0 ? digits : digits.substring(0, point);
        String parts = point < 0 ? "" : digits.substring(point + 1);
        int end = parts.length();
        while (end > leastParts && parts.charAt(end - 1) == '0') end--;
        parts = parts.substring(0, end);
        int start = 0;
        while (start < whole.length() && whole.charAt(start) == '0') start++;
        whole = whole.substring(start);
        while (whole.length() < leastWhole) whole = "0" + whole;
        if (whole.isEmpty() && parts.isEmpty()) whole = "0";
        StringBuilder out = new StringBuilder(minus ? minusBefore == null ? symbols.getMinusSign() + before : minusBefore : before);
        for (int i = 0; i < whole.length(); i++) {
            if (i > 0 && group > 0 && (whole.length() - i) % group == 0) out.append(symbols.getGroupingSeparator());
            out.append(whole.charAt(i));
        }
        if (!parts.isEmpty()) out.append(symbols.getDecimalSeparator()).append(parts);
        return out.append(minus && minusBefore != null ? minusAfter : after).toString();
    }

    public String format(double value) {
        if (Double.isNaN(value)) return "NaN";
        boolean minus = value < 0 || value == 0 && 1 / value < 0;
        if (Double.isInfinite(value)) return (minus ? "-" : "") + before + "\u221e" + after;
        String digits = new BigDecimal(Math.abs(value) * by).setScale(mostParts, turned(minus)).toPlainString();
        return write(digits, minus);
    }

    // The size is rounded without its sign, so up and down change places below zero.
    private RoundingMode turned(boolean minus) {
        if (!minus) return rounding;
        return rounding == RoundingMode.CEILING ? RoundingMode.FLOOR : rounding == RoundingMode.FLOOR ? RoundingMode.CEILING : rounding;
    }

    public String format(long value) {
        return write(BigDecimal.valueOf(value));
    }

    public Number parse(String text) throws ParseException {
        int at = 0;
        boolean minus = false;
        if (text.startsWith(symbols.getMinusSign() + before)) {
            minus = true;
            at = 1 + before.length();
        } else if (text.startsWith(before)) at = before.length();
        StringBuilder digits = new StringBuilder();
        boolean point = false;
        for (; at < text.length(); at++) {
            char c = text.charAt(at);
            if (Character.isDigit(c)) digits.append(Character.digit(c, 10));
            else if (c == symbols.getDecimalSeparator() && !point) {
                point = true;
                digits.append('.');
            } else if (c != symbols.getGroupingSeparator() || point) break;
        }
        if (digits.length() == 0 || digits.toString().equals(".")) throw new ParseException("Unparseable number: \"" + text + "\"", 0);
        double value = Double.parseDouble(digits.toString()) / by;
        if (minus) value = -value;
        if (value == Math.rint(value) && Math.abs(value) < 9e15) return (long) value;
        return value;
    }

    public void setMaximumFractionDigits(int count) {
        mostParts = count;
        leastParts = Math.min(leastParts, count);
    }

    public void setMinimumFractionDigits(int count) {
        leastParts = count;
        mostParts = Math.max(mostParts, count);
    }

    public void setMinimumIntegerDigits(int count) {
        leastWhole = count;
    }

    public void setGroupingUsed(boolean used) {
        group = used ? Math.max(group, 3) : 0;
    }

    public void setGroupingSize(int size) {
        group = size;
    }

    public void setRoundingMode(RoundingMode mode) {
        rounding = mode;
    }

    public void setDecimalFormatSymbols(DecimalFormatSymbols symbols) {
        this.symbols = symbols;
    }

    public DecimalFormatSymbols getDecimalFormatSymbols() {
        return symbols;
    }

    public String toPattern() {
        return pattern;
    }
}
