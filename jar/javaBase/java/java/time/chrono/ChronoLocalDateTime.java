package java.time.chrono;

import java.time.temporal.ChronoField;
import java.time.temporal.Temporal;

public interface ChronoLocalDateTime<D extends ChronoLocalDate> extends Temporal, Comparable<ChronoLocalDateTime<?>> {
    D toLocalDate();

    private long moment() {
        return toLocalDate().toEpochDay() * 86400000L + getLong(ChronoField.MILLI_OF_DAY);
    }

    default int compareTo(ChronoLocalDateTime<?> o) {
        return Long.compare(moment(), o.moment());
    }

    default boolean isAfter(ChronoLocalDateTime<?> o) {
        return moment() > o.moment();
    }

    default boolean isBefore(ChronoLocalDateTime<?> o) {
        return moment() < o.moment();
    }

    default boolean isEqual(ChronoLocalDateTime<?> o) {
        return moment() == o.moment();
    }
}
