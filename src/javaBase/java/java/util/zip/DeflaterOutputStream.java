package java.util.zip;

import java.io.ByteArrayOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

public class DeflaterOutputStream extends FilterOutputStream {
    private final ByteArrayOutputStream in = new ByteArrayOutputStream();
    private boolean done;

    public DeflaterOutputStream(OutputStream out) {
        super(out);
    }

    public DeflaterOutputStream(OutputStream out, Deflater by) {
        super(out);
    }

    byte[] packed(byte[] all) {
        return Deflater.pack(all, false);
    }

    public void write(int b) {
        in.write(b);
    }

    public void write(byte[] b, int from, int count) {
        in.write(b, from, count);
    }

    public void finish() throws IOException {
        if (done) return;
        done = true;
        out.write(packed(in.toByteArray()));
    }

    public void close() throws IOException {
        finish();
        super.close();
    }
}
