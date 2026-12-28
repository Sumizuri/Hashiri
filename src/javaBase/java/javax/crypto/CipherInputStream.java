package javax.crypto;

import java.io.ByteArrayInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;

public class CipherInputStream extends FilterInputStream {
    private final InputStream from;
    private final Cipher by;
    private boolean open;

    public CipherInputStream(InputStream from, Cipher by) {
        super(new ByteArrayInputStream(new byte[0]));
        this.from = from;
        this.by = by;
    }

    private void open() throws IOException {
        if (open) return;
        open = true;
        try {
            in = new ByteArrayInputStream(by.doFinal(from.readAllBytes()));
        } catch (GeneralSecurityException wrong) {
            throw new IOException(wrong);
        }
    }

    public int read() throws IOException {
        open();
        return in.read();
    }

    public int read(byte[] b, int at, int count) throws IOException {
        open();
        return in.read(b, at, count);
    }

    public void close() throws IOException {
        from.close();
    }
}
