package java.text;

public final class Normalizer {
    public enum Form {
        NFD, NFC, NFKD, NFKC
    }

    private Normalizer() {
    }

    private static native String change(String text, String form);

    public static String normalize(CharSequence text, Form form) {
        return change(text.toString(), form.name());
    }

    public static boolean isNormalized(CharSequence text, Form form) {
        return normalize(text, form).equals(text.toString());
    }
}
