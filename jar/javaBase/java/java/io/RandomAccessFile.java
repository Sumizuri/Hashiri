package java.io;

import java.util.Arrays;

public class RandomAccessFile implements Closeable {
    private final File file;
    private byte[] all;
    private int at;

    public RandomAccessFile(File file, String mode) throws FileNotFoundException {
        this.file = file;
        if (mode.startsWith("rw") && !file.isFile()) file.keep(new byte[0]);
        all = file.kept();
    }

    public RandomAccessFile(String path, String mode) throws FileNotFoundException {
        this(new File(path), mode);
    }

    public long length() {
        return all.length;
    }

    public void setLength(long size) {
        all = Arrays.copyOf(all, (int) size);
        file.keep(all);
    }

    public long getFilePointer() {
        return at;
    }

    public void seek(long to) {
        at = (int) to;
    }

    public int read() {
        return at < all.length ? all[at++] & 255 : -1;
    }

    public int read(byte[] b) {
        return read(b, 0, b.length);
    }

    public int read(byte[] b, int from, int count) {
        if (at >= all.length) return -1;
        int n = Math.min(count, all.length - at);
        System.arraycopy(all, at, b, from, n);
        at += n;
        return n;
    }

    public void readFully(byte[] b) throws IOException {
        readFully(b, 0, b.length);
    }

    public void readFully(byte[] b, int from, int count) throws IOException {
        if (at + count > all.length) throw new EOFException();
        read(b, from, count);
    }

    public void write(int b) {
        write(new byte[] {(byte) b});
    }

    public void write(byte[] b) {
        write(b, 0, b.length);
    }

    public void write(byte[] b, int from, int count) {
        if (at + count > all.length) all = Arrays.copyOf(all, at + count);
        System.arraycopy(b, from, all, at, count);
        at += count;
        file.keep(all);
    }

    public void close() {
    }
}
