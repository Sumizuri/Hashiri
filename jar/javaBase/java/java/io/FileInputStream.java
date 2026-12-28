package java.io;

public class FileInputStream extends InputStream {
    private final ByteArrayInputStream in;

    public FileInputStream(File file) throws FileNotFoundException {
        in = new ByteArrayInputStream(file.kept());
    }

    public int read() {
        return in.read();
    }

    public int read(byte[] b, int from, int count) {
        return in.read(b, from, count);
    }

    public int available() {
        return in.available();
    }
}
