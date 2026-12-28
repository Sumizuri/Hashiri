package java.time.chrono;

import java.time.temporal.Temporal;

public interface ChronoLocalDate extends Temporal, Comparable<ChronoLocalDate> {
    long toEpochDay();

    default int compareTo(ChronoLocalDate o) {
        return Long.compare(toEpochDay(), o.toEpochDay());
    }

    default boolean isAfter(ChronoLocalDate o) {
        return toEpochDay() > o.toEpochDay();
    }

    default boolean isBefore(ChronoLocalDate o) {
        return toEpochDay() < o.toEpochDay();
    }

    default boolean isEqual(ChronoLocalDate o) {
        return toEpochDay() == o.toEpochDay();
    }
}
