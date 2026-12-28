package java.time.chrono;

import java.time.Instant;
import java.time.temporal.Temporal;

public interface ChronoZonedDateTime<D extends ChronoLocalDate> extends Temporal, Comparable<ChronoZonedDateTime<?>> {
    Instant toInstant();

    default int compareTo(ChronoZonedDateTime<?> o) {
        return toInstant().compareTo(o.toInstant());
    }

    default boolean isAfter(ChronoZonedDateTime<?> o) {
        return compareTo(o) > 0;
    }

    default boolean isBefore(ChronoZonedDateTime<?> o) {
        return compareTo(o) < 0;
    }

    default boolean isEqual(ChronoZonedDateTime<?> o) {
        return compareTo(o) == 0;
    }
}
