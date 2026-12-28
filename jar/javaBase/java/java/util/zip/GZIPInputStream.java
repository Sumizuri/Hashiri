package java.util.zip;

import java.io.ByteArrayInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

public class GZIPInputStream extends FilterInputStream {
    public GZIPInputStream(InputStream from) throws IOException {
        super(open(from.readAllBytes()));
    }

    public GZIPInputStream(InputStream from, int size) throws IOException {
        this(from);
    }

    private static InputStream open(byte[] b) throws IOException {
        if (b.length < 18 || (b[0] & 255) != 31 || (b[1] & 255) != 139) throw new ZipException("Not in GZIP format");
        int at = 10;
        if ((b[3] & 4) != 0) at += 2 + (b[at] & 255) + ((b[at + 1] & 255) << 8);
        if ((b[3] & 8) != 0) while (b[at++] != 0) ;
        if ((b[3] & 16) != 0) while (b[at++] != 0) ;
        if ((b[3] & 2) != 0) at += 2;
        Inflater inflater = new Inflater(true);
        inflater.setInput(b, at, b.length - at - 8);
        return new ByteArrayInputStream(inflater.all());
    }
}
