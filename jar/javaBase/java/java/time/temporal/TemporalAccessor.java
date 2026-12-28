package java.time.temporal;

public interface TemporalAccessor {
    long getLong(TemporalField field);

    default int get(TemporalField field) {
        return (int) getLong(field);
    }

    default boolean isSupported(TemporalField field) {
        try {
            getLong(field);
            return true;
        } catch (UnsupportedTemporalTypeException missing) {
            return false;
        }
    }

    default <R> R query(TemporalQuery<R> query) {
        return query.queryFrom(this);
    }
}
