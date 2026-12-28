package java.util;

public final class Locale {
    private final String language;
    private final String country;
    private final String script;

    public static final Locale ROOT = new Locale("", "");
    public static final Locale ENGLISH = new Locale("en", "");
    public static final Locale US = new Locale("en", "US");
    public static final Locale UK = new Locale("en", "GB");
    public static final Locale CANADA = new Locale("en", "CA");
    public static final Locale FRENCH = new Locale("fr", "");
    public static final Locale FRANCE = new Locale("fr", "FR");
    public static final Locale GERMAN = new Locale("de", "");
    public static final Locale GERMANY = new Locale("de", "DE");
    public static final Locale ITALIAN = new Locale("it", "");
    public static final Locale ITALY = new Locale("it", "IT");
    public static final Locale JAPANESE = new Locale("ja", "");
    public static final Locale JAPAN = new Locale("ja", "JP");
    public static final Locale KOREAN = new Locale("ko", "");
    public static final Locale KOREA = new Locale("ko", "KR");
    public static final Locale CHINESE = new Locale("zh", "");
    public static final Locale CHINA = new Locale("zh", "CN");
    public static final Locale SIMPLIFIED_CHINESE = CHINA;
    public static final Locale TAIWAN = new Locale("zh", "TW");
    public static final Locale TRADITIONAL_CHINESE = TAIWAN;

    public Locale(String language) {
        this(language, "");
    }

    public Locale(String language, String country) {
        this(language, country, "", 0);
    }

    public Locale(String language, String country, String variant) {
        this(language, country, "", 0);
    }

    private Locale(String language, String country, String script, int own) {
        this.language = language.toLowerCase();
        this.country = country.toUpperCase();
        this.script = script;
    }

    // What the system calls a language or a country, by the kind of name.
    private static native String words(String kind, String first, String second);

    public static Locale getDefault() {
        return forLanguageTag(words("default", "", ""));
    }

    public static Locale forLanguageTag(String tag) {
        String language = "";
        String country = "";
        String script = "";
        String[] parts = tag.replace('_', '-').split("-");
        for (int i = 0; i < parts.length; i++) {
            if (i == 0) language = parts[i].equals("und") ? "" : parts[i];
            else if (parts[i].length() == 4) script = parts[i];
            else if (parts[i].length() == 2 || parts[i].length() == 3) country = parts[i];
            else break;
        }
        return new Locale(language, country, script, 0);
    }

    public String getLanguage() {
        return language;
    }

    public String getCountry() {
        return country;
    }

    public String getScript() {
        return script;
    }

    public String getVariant() {
        return "";
    }

    public String toLanguageTag() {
        String tag = language.isEmpty() ? "und" : language;
        if (!script.isEmpty()) tag += "-" + script;
        if (!country.isEmpty()) tag += "-" + country;
        return tag;
    }

    public String getDisplayLanguage() {
        return words("language", toLanguageTag(), "");
    }

    public String getDisplayLanguage(Locale in) {
        return words("language", toLanguageTag(), in.toLanguageTag());
    }

    public String getDisplayName() {
        return words("name", toLanguageTag(), "");
    }

    public String getDisplayName(Locale in) {
        return words("name", toLanguageTag(), in.toLanguageTag());
    }

    public String getDisplayCountry() {
        return words("country", toLanguageTag(), "");
    }

    public String toString() {
        return country.isEmpty() ? language : language + "_" + country;
    }

    public boolean equals(Object o) {
        return o instanceof Locale && ((Locale) o).toLanguageTag().equals(toLanguageTag());
    }

    public int hashCode() {
        return toLanguageTag().hashCode();
    }

    public static final class Builder {
        private String language = "";
        private String country = "";
        private String script = "";

        public Builder setLanguage(String language) {
            this.language = language == null ? "" : language;
            return this;
        }

        public Builder setRegion(String country) {
            this.country = country == null ? "" : country;
            return this;
        }

        public Builder setScript(String script) {
            this.script = script == null ? "" : script;
            return this;
        }

        public Builder setLanguageTag(String tag) {
            Locale from = forLanguageTag(tag);
            language = from.language;
            country = from.country;
            script = from.script;
            return this;
        }

        public Locale build() {
            return new Locale(language, country, script, 0);
        }
    }

    public static String[] getISOLanguages() {
        return words("languages", "", "").split("\\|");
    }

    public static String[] getISOCountries() {
        return words("countries", "", "").split("\\|");
    }

    public static Locale[] getAvailableLocales() {
        String[] all = getISOLanguages();
        Locale[] out = new Locale[all.length];
        for (int i = 0; i < all.length; i++) out[i] = new Locale(all[i]);
        return out;
    }

    public String getISO3Language() {
        return language.isEmpty() ? "" : words("language3", toLanguageTag(), "");
    }

    public static Locale of(String language) {
        return new Locale(language);
    }

    public static Locale of(String language, String country) {
        return new Locale(language, country);
    }

    public static Locale getDefault(Category kind) {
        return getDefault();
    }

    public static void setDefault(Locale locale) {
    }

    public String getDisplayCountry(Locale in) {
        return words("country", toLanguageTag(), in.toLanguageTag());
    }

    public String getDisplayScript() {
        return words("script", toLanguageTag(), "");
    }

    public Object clone() {
        return this;
    }

    public enum Category {
        DISPLAY, FORMAT
    }
}
