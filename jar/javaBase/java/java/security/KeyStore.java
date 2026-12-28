package java.security;

import java.io.InputStream;
import java.security.cert.Certificate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;

// Keeps certificates by name. The app itself decides whom it trusts.
public class KeyStore {
    private final LinkedHashMap<String, Certificate> kept = new LinkedHashMap<>();

    private KeyStore() {
    }

    public static KeyStore getInstance(String kind) throws KeyStoreException {
        return new KeyStore();
    }

    public static final String getDefaultType() {
        return "jks";
    }

    public final void load(LoadStoreParameter from) {
    }

    public final void load(InputStream from, char[] password) {
    }

    public final void setCertificateEntry(String name, Certificate certificate) throws KeyStoreException {
        kept.put(name, certificate);
    }

    public final Certificate getCertificate(String name) throws KeyStoreException {
        return kept.get(name);
    }

    public final Enumeration<String> aliases() throws KeyStoreException {
        return Collections.enumeration(new ArrayList<>(kept.keySet()));
    }

    public final int size() throws KeyStoreException {
        return kept.size();
    }

    public interface LoadStoreParameter {
    }
}
