package java.time.temporal;

public interface Temporal extends TemporalAccessor {
    Temporal plus(long amount, TemporalUnit unit);

    default Temporal minus(long amount, TemporalUnit unit) {
        return plus(-amount, unit);
    }

    default Temporal plus(TemporalAmount amount) {
        return amount.addTo(this);
    }

    default Temporal minus(TemporalAmount amount) {
        return amount.subtractFrom(this);
    }
}
