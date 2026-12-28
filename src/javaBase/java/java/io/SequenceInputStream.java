package java.io;

import java.util.Arrays;
import java.util.Collections;
import java.util.Enumeration;

public class SequenceInputStream extends InputStream {
    private final Enumeration<? extends InputStream> rest;
    private InputStream now;

    public SequenceInputStream(Enumeration<? extends InputStream> all) {
        rest = all;
        now = rest.hasMoreElements() ? rest.nextElement() : null;
    }

    public SequenceInputStream(InputStream a, InputStream b) {
        this(Collections.enumeration(Arrays.asList(a, b)));
    }

    private void step() throws IOException {
        now.close();
        now = rest.hasMoreElements() ? rest.nextElement() : null;
    }

    public int read() throws IOException {
        for (; now != null; step()) {
            int c = now.read();
            if (c >= 0) return c;
        }
        return -1;
    }

    public int read(byte[] b, int from, int count) throws IOException {
        if (count == 0) return 0;
        for (; now != null; step()) {
            int n = now.read(b, from, count);
            if (n > 0) return n;
        }
        return -1;
    }

    public int available() throws IOException {
        return now == null ? 0 : now.available();
    }

    public void close() throws IOException {
        while (now != null) step();
    }
}
