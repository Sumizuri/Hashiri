package java.nio.charset;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;

// Turns bytes into text piece by piece, and cuts only where no letter is split in two.
public class CharsetDecoder {
    private final Charset charset;
    private String text = "";
    private int at;

    CharsetDecoder(Charset charset) {
        this.charset = charset;
    }

    public final Charset charset() {
        return charset;
    }

    public final CharsetDecoder onMalformedInput(CodingErrorAction action) {
        return this;
    }

    public final CharsetDecoder onUnmappableCharacter(CodingErrorAction action) {
        return this;
    }

    // How many of these bytes surely end with a whole letter.
    private int whole(byte[] b, int from, int count) {
        String name = charset.name();
        if (name.equals("US-ASCII") || name.startsWith("ISO-8859") || name.startsWith("WINDOWS-125")) return count;
        if (name.startsWith("UTF-16")) return count & ~1;
        if (name.equals("UTF-8")) {
            for (int back = 1; back <= Math.min(3, count); back++) {
                int c = b[from + count - back] & 255;
                if (c < 128) return count;
                if (c >= 192) return back < (c >= 240 ? 4 : c >= 224 ? 3 : 2) ? count - back : count;
            }
            return count;
        }
        // No letter of the other sets ever ends in one of these low bytes.
        for (int n = count; n > 0; n--) if (b[from + n - 1] >= 0 && b[from + n - 1] < 48) return n;
        return 0;
    }

    public final CoderResult decode(ByteBuffer in, CharBuffer out, boolean end) {
        if (at >= text.length()) {
            int from = in.arrayOffset() + in.position();
            int count = in.remaining();
            if (!end) {
                int safe = whole(in.array(), from, count);
                if (safe > 0 || count < in.capacity()) count = safe;
            }
            text = count == 0 ? "" : new String(in.array(), from, count, charset);
            at = 0;
            in.position(in.position() + count);
        }
        at += out.fill(text, at);
        return at < text.length() ? CoderResult.OVERFLOW : CoderResult.UNDERFLOW;
    }

    public final CoderResult flush(CharBuffer out) {
        return CoderResult.UNDERFLOW;
    }

    public final CharBuffer decode(ByteBuffer in) {
        byte[] all = new byte[in.remaining()];
        in.get(all);
        return CharBuffer.wrap(new String(all, charset));
    }

    public final CharsetDecoder reset() {
        return this;
    }
}
