package java.io;

public class FileOutputStream extends OutputStream {
    private final File file;
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    public FileOutputStream(File file) throws FileNotFoundException {
        this(file, false);
    }

    public FileOutputStream(File file, boolean more) throws FileNotFoundException {
        this.file = file;
        if (more && file.exists()) out.write(file.kept(), 0, (int) file.length());
        file.keep(out.toByteArray());
    }

    public void write(int b) {
        out.write(b);
    }

    public void write(byte[] b, int from, int count) {
        out.write(b, from, count);
    }

    public void flush() {
        file.keep(out.toByteArray());
    }

    public void close() {
        flush();
    }
}
