package java.net;

import java.io.ByteArrayOutputStream;
import java.io.UnsupportedEncodingException;
import java.nio.charset.Charset;

public class URLDecoder {
    private URLDecoder() {
    }

    public static String decode(String text, Charset charset) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length();) {
            char c = text.charAt(i);
            if (c != '%') {
                out.append(c == '+' ? ' ' : c);
                i++;
                continue;
            }
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            while (i < text.length() && text.charAt(i) == '%') {
                if (i + 3 > text.length()) throw new IllegalArgumentException("URLDecoder: Incomplete trailing escape (%) pattern");
                bytes.write(Integer.parseInt(text.substring(i + 1, i + 3), 16));
                i += 3;
            }
            out.append(new String(bytes.toByteArray(), charset));
        }
        return out.toString();
    }

    public static String decode(String text, String charset) throws UnsupportedEncodingException {
        return decode(text, Charset.forName(charset));
    }

    public static String decode(String text) {
        return decode(text, Charset.forName("UTF-8"));
    }
}
