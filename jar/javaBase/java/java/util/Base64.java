package java.util;

import java.nio.charset.StandardCharsets;

public class Base64 {
    private Base64() {
    }

    static native String encode(byte[] bytes, boolean url, boolean pad);

    static native byte[] decode(String text, int kind);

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
        return new Decoder(0);
    }

    public static Decoder getUrlDecoder() {
        return new Decoder(1);
    }

    public static Decoder getMimeDecoder() {
        return new Decoder(2);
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
        private final int kind;

        Decoder(int kind) {
            this.kind = kind;
        }

        public byte[] decode(String text) {
            return Base64.decode(text, kind);
        }

        public byte[] decode(byte[] text) {
            return Base64.decode(new String(text, StandardCharsets.ISO_8859_1), kind);
        }
    }
}
