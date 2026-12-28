package java.util;

import java.nio.charset.Charset;

public class Base64 {
    private Base64() {
    }

    static native String encode(byte[] bytes, boolean url, boolean pad);

    static native byte[] decode(String text);

    public static Encoder getEncoder() {
        return new Encoder(false, true);
    }

    public static Encoder getUrlEncoder() {
        return new Encoder(true, true);
    }

    public static Encoder getMimeEncoder() {
        return new Encoder(false, true);
    }

    public static Decoder getDecoder() {
        return new Decoder();
    }

    public static Decoder getUrlDecoder() {
        return new Decoder();
    }

    public static Decoder getMimeDecoder() {
        return new Decoder();
    }

    public static class Encoder {
        private final boolean url;
        private final boolean pad;

        Encoder(boolean url, boolean pad) {
            this.url = url;
            this.pad = pad;
        }

        public Encoder withoutPadding() {
            return new Encoder(url, false);
        }

        public String encodeToString(byte[] bytes) {
            return Base64.encode(bytes, url, pad);
        }

        public byte[] encode(byte[] bytes) {
            return encodeToString(bytes).getBytes();
        }
    }

    public static class Decoder {
        Decoder() {
        }

        public byte[] decode(String text) {
            return Base64.decode(text);
        }

        public byte[] decode(byte[] text) {
            return Base64.decode(new String(text));
        }
    }
}
