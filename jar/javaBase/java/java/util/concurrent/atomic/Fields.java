package java.util.concurrent.atomic;

final class Fields {
    static native String key(Class<?> type, String name);

    static native int getInteger(Object target, String key);

    static native void setInteger(Object target, String key, int value);

    static native long getLong(Object target, String key);

    static native void setLong(Object target, String key, long value);

    static native Object get(Object target, String key);

    static native void set(Object target, String key, Object value);
}
