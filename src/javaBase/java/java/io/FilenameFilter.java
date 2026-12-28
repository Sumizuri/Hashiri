package java.io;

public interface FilenameFilter {
    boolean accept(File in, String name);
}
