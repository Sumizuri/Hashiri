package java.util;

// Words by name, which an extension keeps for each language.
public abstract class ResourceBundle {
    protected ResourceBundle parent;

    protected void setParent(ResourceBundle parent) {
        this.parent = parent;
    }

    protected abstract Object handleGetObject(String key);

    public abstract Enumeration<String> getKeys();

    public boolean containsKey(String key) {
        return handleGetObject(key) != null || parent != null && parent.containsKey(key);
    }

    public Set<String> keySet() {
        return new HashSet<>(Collections.list(getKeys()));
    }

    public final Object getObject(String key) {
        Object found = handleGetObject(key);
        if (found == null && parent != null) found = parent.getObject(key);
        if (found == null) throw new MissingResourceException("Nothing is called " + key, getClass().getName(), key);
        return found;
    }

    public final String getString(String key) {
        return (String) getObject(key);
    }
}
