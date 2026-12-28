package java.util.zip;

public class ZipEntry {
    public static final int STORED = 0;
    public static final int DEFLATED = 8;
    private final String name;
    int method;
    int start;
    int packed;
    long size = -1;
    long crc = -1;

    public ZipEntry(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public boolean isDirectory() {
        return name.endsWith("/");
    }

    public long getSize() {
        return size;
    }

    public long getCompressedSize() {
        return packed;
    }

    public long getCrc() {
        return crc;
    }

    public int getMethod() {
        return method;
    }

    public String toString() {
        return name;
    }
}
