package java.net;

import java.io.IOException;
import java.io.InputStream;

public class URLConnection {
    private static final String KINDS = " jpg:image/jpeg jpeg:image/jpeg png:image/png gif:image/gif webp:image/webp avif:image/avif bmp:image/bmp svg:image/svg+xml jxl:image/jxl heic:image/heic html:text/html htm:text/html txt:text/plain css:text/css js:text/javascript json:application/json xml:application/xml pdf:application/pdf zip:application/zip mp4:video/mp4 webm:video/webm mp3:audio/mpeg ";
    protected URL url;

    protected URLConnection(URL url) {
        this.url = url;
    }

    public URL getURL() {
        return url;
    }

    public void connect() throws IOException {
    }

    public void setConnectTimeout(int millis) {
    }

    public void setReadTimeout(int millis) {
    }

    public void setUseCaches(boolean use) {
    }

    public InputStream getInputStream() throws IOException {
        return url.openStream();
    }

    public String getContentType() {
        return guessContentTypeFromName(url.getFile());
    }

    public static String guessContentTypeFromName(String name) {
        String plain = name.toLowerCase();
        for (char mark : new char[] {'#', '?'}) if (plain.indexOf(mark) >= 0) plain = plain.substring(0, plain.indexOf(mark));
        int at = KINDS.indexOf(" " + plain.substring(plain.lastIndexOf('.') + 1) + ":");
        if (at < 0 || plain.indexOf('.') < 0) return null;
        return KINDS.substring(KINDS.indexOf(':', at) + 1, KINDS.indexOf(' ', at + 1));
    }
}
