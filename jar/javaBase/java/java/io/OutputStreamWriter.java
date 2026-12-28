package java.io;

import java.nio.charset.Charset;

public class OutputStreamWriter extends Writer {
    private final OutputStream out;
    private final Charset charset;

    public OutputStreamWriter(OutputStream out) {
        this(out, Charset.defaultCharset());
    }

    public OutputStreamWriter(OutputStream out, Charset charset) {
        this.out = out;
        this.charset = charset;
    }

    public void write(char[] b, int from, int count) throws IOException {
        out.write(new String(b, from, count).getBytes(charset));
    }

    public void flush() throws IOException {
        out.flush();
    }

    public void close() throws IOException {
        out.close();
    }
}
