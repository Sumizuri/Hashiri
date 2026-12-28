package java.security;

import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.InvalidParameterSpecException;

public class AlgorithmParameters {
    private final String name;
    private AlgorithmParameterSpec from;

    private AlgorithmParameters(String name) {
        this.name = name;
    }

    public static AlgorithmParameters getInstance(String name) throws NoSuchAlgorithmException {
        return new AlgorithmParameters(name);
    }

    public final String getAlgorithm() {
        return name;
    }

    public final void init(AlgorithmParameterSpec from) throws InvalidParameterSpecException {
        this.from = from;
    }

    public final <T extends AlgorithmParameterSpec> T getParameterSpec(Class<T> type) throws InvalidParameterSpecException {
        if (from instanceof ECGenParameterSpec && type == ECParameterSpec.class) {
            String curve = ((ECGenParameterSpec) from).getName();
            ECParameterSpec found = ECParameterSpec.named(curve);
            if (found == null) throw new InvalidParameterSpecException("Unknown curve name: " + curve);
            return type.cast(found);
        }
        return type.cast(from);
    }
}
