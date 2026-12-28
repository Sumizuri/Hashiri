package java.text;

import java.util.Locale;

public class DecimalFormatSymbols implements Cloneable {
    private char point = '.';
    private char group = ',';
    private char minus = '-';
    private char percent = '%';

    public DecimalFormatSymbols() {
        this(Locale.getDefault());
    }

    public DecimalFormatSymbols(Locale locale) {
        String language = " " + locale.getLanguage() + " ";
        if (locale.getCountry().equals("MX") || locale.getCountry().equals("CH")) return;
        if (" de es it id nl tr el da pt ro sl hr sr vi ca ".contains(language)) {
            point = ',';
            group = '.';
        } else if (" fr ru uk pl cs sk bg fi sv nb no hu lt lv et kk be ".contains(language)) {
            point = ',';
            group = language.equals(" fr ") ? '\u202f' : '\u00a0';
        }
    }

    public static DecimalFormatSymbols getInstance() {
        return new DecimalFormatSymbols();
    }

    public static DecimalFormatSymbols getInstance(Locale locale) {
        return new DecimalFormatSymbols(locale);
    }

    public char getDecimalSeparator() {
        return point;
    }

    public void setDecimalSeparator(char c) {
        point = c;
    }

    public char getGroupingSeparator() {
        return group;
    }

    public void setGroupingSeparator(char c) {
        group = c;
    }

    public char getMinusSign() {
        return minus;
    }

    public void setMinusSign(char c) {
        minus = c;
    }

    public char getPercent() {
        return percent;
    }
}
