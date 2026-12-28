package java.time.temporal;

public interface TemporalAmount {
    Temporal addTo(Temporal to);

    Temporal subtractFrom(Temporal from);
}
