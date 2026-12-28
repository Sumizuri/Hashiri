package java.util.zip;

import java.io.IOException;
import java.io.OutputStream;

public class GZIPOutputStream extends DeflaterOutputStream {
    public GZIPOutputStream(OutputStream out) throws IOException {
        super(out);
    }

    public GZIPOutputStream(OutputStream out, int size) throws IOException {
        super(out);
    }

    byte[] packed(byte[] all) {
        byte[] body = Deflater.pack(all, true);
        byte[] out = new byte[body.length + 18];
        out[0] = 31;
        out[1] = (byte) 139;
        out[2] = 8;
        System.arraycopy(body, 0, out, 10, body.length);
        CRC32 sum = new CRC32();
        sum.update(all);
        for (int i = 0; i < 4; i++) {
            out[body.length + 10 + i] = (byte) (sum.getValue() >> i * 8);
            out[body.length + 14 + i] = (byte) (all.length >> i * 8);
        }
        return out;
    }
}
