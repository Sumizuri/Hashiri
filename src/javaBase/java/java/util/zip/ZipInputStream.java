package java.util.zip;

import java.io.ByteArrayInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

public class ZipInputStream extends FilterInputStream {
    private final Charset charset;
    private final InputStream from;
    private byte[] all;
    private ArrayList<ZipEntry> entries;
    private int next;

    public ZipInputStream(InputStream from) {
        this(from, StandardCharsets.UTF_8);
    }

    public ZipInputStream(InputStream from, Charset charset) {
        super(new ByteArrayInputStream(new byte[0]));
        this.from = from;
        this.charset = charset;
    }

    private int number(int at, int size) {
        int out = 0;
        for (int i = size - 1; i >= 0; i--) out = out << 8 | all[at + i] & 255;
        return out;
    }

    // The list of files stands at the end, and it knows the sizes even when the files themselves do not.
    private void open() throws IOException {
        all = from.readAllBytes();
        entries = new ArrayList<>();
        int end = all.length - 22;
        while (end >= 0 && number(end, 4) != 0x06054b50) end--;
        if (end < 0) return;
        int at = number(end + 16, 4);
        for (int i = number(end + 10, 2); i > 0 && number(at, 4) == 0x02014b50; i--) {
            int length = number(at + 28, 2);
            ZipEntry entry = new ZipEntry(new String(all, at + 46, length, (number(at + 8, 2) & 2048) != 0 ? StandardCharsets.UTF_8 : charset));
            entry.method = number(at + 10, 2);
            entry.crc = number(at + 16, 4) & 0xffffffffL;
            entry.packed = number(at + 20, 4);
            entry.size = number(at + 24, 4) & 0xffffffffL;
            int head = number(at + 42, 4);
            entry.start = head + 30 + number(head + 26, 2) + number(head + 28, 2);
            entries.add(entry);
            at += 46 + length + number(at + 30, 2) + number(at + 32, 2);
        }
    }

    public ZipEntry getNextEntry() throws IOException {
        if (entries == null) open();
        if (next >= entries.size()) return null;
        ZipEntry entry = entries.get(next++);
        if (entry.method == ZipEntry.STORED) in = new ByteArrayInputStream(all, entry.start, entry.packed);
        else {
            Inflater inflater = new Inflater(true);
            inflater.setInput(all, entry.start, entry.packed);
            in = new ByteArrayInputStream(inflater.all());
        }
        return entry;
    }

    public void closeEntry() {
        in = new ByteArrayInputStream(new byte[0]);
    }

    public void close() throws IOException {
        from.close();
    }
}
