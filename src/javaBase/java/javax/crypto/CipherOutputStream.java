package javax.crypto;

import java.io.ByteArrayOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.security.GeneralSecurityException;

public class CipherOutputStream extends FilterOutputStream {
    private final Cipher by;
    private boolean closed;

    public CipherOutputStream(OutputStream out, Cipher by) {
        super(out);
        this.by = by;
    }

    public void write(int b) throws IOException {
        by.update(new byte[] {(byte) b});
    }

    public void write(byte[] b, int from, int count) throws IOException {
        by.update(b, from, count);
    }

    public void close() throws IOException {
        if (closed) return;
        closed = true;
        try {
            out.write(by.doFinal());
        } catch (GeneralSecurityException wrong) {
            throw new IOException(wrong);
        }
        out.close();
    }
}
