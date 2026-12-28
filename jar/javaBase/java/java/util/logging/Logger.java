package java.util.logging;

public class Logger {
    private final String name;
    private Level level = Level.INFO;

    protected Logger(String name) {
        this.name = name;
    }

    public static Logger getLogger(String name) {
        return new Logger(name);
    }

    public static Logger getAnonymousLogger() {
        return new Logger("");
    }

    public String getName() {
        return name;
    }

    public void setLevel(Level level) {
        this.level = level;
    }

    public Level getLevel() {
        return level;
    }

    public boolean isLoggable(Level at) {
        return at.intValue() >= level.intValue() && level != Level.OFF;
    }

    public void log(Level at, String text) {
        if (isLoggable(at)) System.out.println(text);
    }

    public void log(Level at, String text, Object value) {
        log(at, text);
    }

    public void log(Level at, String text, Object[] values) {
        log(at, text);
    }

    public void log(Level at, String text, Throwable error) {
        log(at, text + " " + error);
    }

    public void severe(String text) {
        log(Level.SEVERE, text);
    }

    public void warning(String text) {
        log(Level.WARNING, text);
    }

    public void info(String text) {
        log(Level.INFO, text);
    }

    public void config(String text) {
        log(Level.CONFIG, text);
    }

    public void fine(String text) {
        log(Level.FINE, text);
    }

    public void finer(String text) {
        log(Level.FINER, text);
    }

    public void finest(String text) {
        log(Level.FINEST, text);
    }
}
