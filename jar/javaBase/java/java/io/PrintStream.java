package java.io;

// What a program prints goes to the log of the app, one line at a time.
public class PrintStream extends OutputStream {
    private final StringBuilder line = new StringBuilder();

    public PrintStream(OutputStream out) {
    }

    private static native void say(String text);

    public void write(int b) {
        print(String.valueOf((char) (b & 255)));
    }

    public void print(String text) {
        line.append(text);
        for (int at; (at = line.indexOf("\n")) >= 0;) {
            say(line.substring(0, at));
            line.delete(0, at + 1);
        }
    }

    public void print(Object o) {
        print(String.valueOf(o));
    }

    public void println() {
        print("\n");
    }

    public void println(String text) {
        print(text + "\n");
    }

    public void println(Object o) {
        print(o + "\n");
    }

    public PrintStream format(String text, Object... args) {
        print(String.format(text, args));
        return this;
    }

    public PrintStream printf(String text, Object... args) {
        return format(text, args);
    }
}
