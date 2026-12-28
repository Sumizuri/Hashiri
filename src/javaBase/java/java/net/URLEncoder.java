package java.net;

import java.io.UnsupportedEncodingException;
import java.nio.charset.Charset;

public class URLEncoder {
    private URLEncoder() {
    }

    public static String encode(String text, Charset charset) {
        StringBuilder out = new StringBuilder();
        for (byte b : text.getBytes(charset)) {
            char c = (char) (b & 255);
            if (c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || c == '.' || c == '-' || c == '*' || c == '_') out.append(c);
            else if (c == ' ') out.append('+');
            else out.append('%').append("0123456789ABCDEF".charAt(c >> 4)).append("0123456789ABCDEF".charAt(c & 15));
        }
        return out.toString();
    }

    public static String encode(String text, String charset) throws UnsupportedEncodingException {
        return encode(text, Charset.forName(charset));
    }

    public static String encode(String text) {
        return encode(text, Charset.forName("UTF-8"));
    }
}
