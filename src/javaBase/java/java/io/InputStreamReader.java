package java.io;

import java.nio.charset.Charset;

// Reads the whole stream at the first question, as nothing here arrives bit by bit.
public class InputStreamReader extends Reader {
    private final InputStream in;
    private final Charset charset;
    private StringReader text;

    public InputStreamReader(InputStream in) {
        this(in, Charset.defaultCharset());
    }

    public InputStreamReader(InputStream in, String charset) {
        this(in, Charset.forName(charset));
    }

    public InputStreamReader(InputStream in, Charset charset) {
        this.in = in;
        this.charset = charset;
    }

    public int read(char[] b, int from, int count) throws IOException {
        if (text == null) text = new StringReader(new String(in.readAllBytes(), charset));
        return text.read(b, from, count);
    }

    public void close() throws IOException {
        in.close();
    }
}
