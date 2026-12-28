package java.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;

public class PropertyResourceBundle extends ResourceBundle {
    private final Properties words = new Properties();

    public PropertyResourceBundle(InputStream in) throws IOException {
        words.load(in);
    }

    public PropertyResourceBundle(Reader in) throws IOException {
        words.load(in);
    }

    public Object handleGetObject(String key) {
        return words.getProperty(key);
    }

    public Enumeration<String> getKeys() {
        return Collections.enumeration(words.stringPropertyNames());
    }
}
