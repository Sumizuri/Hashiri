package java.io;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;

// Files here live only as long as the source does, in memory.
public class File implements Serializable, Comparable<File> {
    public static final String separator = "/";
    public static final char separatorChar = '/';
    static final HashMap<String, byte[]> KEPT = new HashMap<>();
    static final HashMap<String, Long> CHANGED = new HashMap<>();
    private static final HashSet<String> FOLDERS = new HashSet<>();
    private final String path;

    public File(String path) {
        this.path = path;
    }

    public File(File parent, String name) {
        this(parent == null ? name : parent.path + "/" + name);
    }

    public File(String parent, String name) {
        this(parent == null ? name : parent + "/" + name);
    }

    public static File createTempFile(String prefix, String suffix) {
        return createTempFile(prefix, suffix, new File("/tmp"));
    }

    public static File createTempFile(String prefix, String suffix, File in) {
        File made = new File(in == null ? new File("/tmp") : in, prefix + Long.toUnsignedString(System.nanoTime() + KEPT.size(), 36) + (suffix == null ? ".tmp" : suffix));
        made.keep(new byte[0]);
        return made;
    }

    // Reads all of a kept file, or fails as a missing file does.
    public byte[] kept() throws FileNotFoundException {
        byte[] bytes = KEPT.get(path);
        if (bytes == null) throw new FileNotFoundException(path);
        return bytes;
    }

    public void keep(byte[] bytes) {
        KEPT.put(path, bytes);
        CHANGED.put(path, System.currentTimeMillis());
    }

    public String getPath() {
        return path;
    }

    public String getAbsolutePath() {
        return path;
    }

    public String getName() {
        return path.substring(path.lastIndexOf('/') + 1);
    }

    public String getParent() {
        int at = path.lastIndexOf('/');
        return at < 0 ? null : path.substring(0, at);
    }

    public File getParentFile() {
        String parent = getParent();
        return parent == null ? null : new File(parent);
    }

    public boolean exists() {
        return isFile() || isDirectory();
    }

    public boolean isFile() {
        return KEPT.containsKey(path);
    }

    public boolean isDirectory() {
        if (FOLDERS.contains(path) || path.equals("/") || path.equals("/tmp")) return true;
        for (String each : KEPT.keySet()) if (each.startsWith(path + "/")) return true;
        return false;
    }

    public boolean mkdirs() {
        return !isFile() && FOLDERS.add(path);
    }

    public boolean mkdir() {
        return mkdirs();
    }

    public boolean createNewFile() {
        if (isFile()) return false;
        keep(new byte[0]);
        return true;
    }

    public boolean delete() {
        if (KEPT.remove(path) != null) return true;
        String[] inside = list();
        return (inside == null || inside.length == 0) && FOLDERS.remove(path);
    }

    public long length() {
        return isFile() ? KEPT.get(path).length : 0;
    }

    public long lastModified() {
        Long at = CHANGED.get(path);
        return at == null ? 0 : at;
    }

    public boolean renameTo(File to) {
        byte[] bytes = KEPT.remove(path);
        if (bytes == null) return false;
        to.keep(bytes);
        return true;
    }

    public int compareTo(File o) {
        return path.compareTo(o.path);
    }

    public String toString() {
        return path;
    }

    public boolean equals(Object o) {
        return o instanceof File && ((File) o).path.equals(path);
    }

    public int hashCode() {
        return path.hashCode();
    }

    public String[] list() {
        if (!isDirectory()) return null;
        HashSet<String> names = new HashSet<>();
        for (String each : KEPT.keySet()) name(each, names);
        for (String each : FOLDERS) name(each, names);
        return names.toArray(new String[0]);
    }

    private void name(String each, HashSet<String> names) {
        String start = path.equals("/") ? path : path + "/";
        if (!each.startsWith(start) || each.length() == start.length()) return;
        int end = each.indexOf('/', start.length());
        names.add(end < 0 ? each.substring(start.length()) : each.substring(start.length(), end));
    }

    public File[] listFiles() {
        return listFiles((FileFilter) null);
    }

    public File[] listFiles(FilenameFilter filter) {
        return listFiles((File each) -> filter == null || filter.accept(this, each.getName()));
    }

    public File[] listFiles(FileFilter filter) {
        String[] names = list();
        if (names == null) return null;
        ArrayList<File> out = new ArrayList<>();
        for (String each : names) {
            File file = new File(this, each);
            if (filter == null || filter.accept(file)) out.add(file);
        }
        return out.toArray(new File[0]);
    }

    public boolean setLastModified(long at) {
        CHANGED.put(path, at);
        return exists();
    }

    public boolean setReadOnly() {
        return exists();
    }

    public boolean setReadable(boolean on) {
        return exists();
    }

    public boolean setWritable(boolean on) {
        return exists();
    }

    public boolean canRead() {
        return exists();
    }

    public boolean canWrite() {
        return true;
    }

    public boolean isHidden() {
        return getName().startsWith(".");
    }

    public boolean isAbsolute() {
        return path.startsWith("/");
    }

    public File getAbsoluteFile() {
        return this;
    }

    public File getCanonicalFile() {
        return this;
    }

    public String getCanonicalPath() {
        return path;
    }

    public void deleteOnExit() {
    }

    public long getFreeSpace() {
        return 1L << 30;
    }

    public long getUsableSpace() {
        return 1L << 30;
    }

    public java.net.URI toURI() {
        return java.net.URI.create("file:" + path);
    }
}
