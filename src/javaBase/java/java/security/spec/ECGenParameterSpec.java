package java.security.spec;

public class ECGenParameterSpec implements AlgorithmParameterSpec {
    private final String name;

    public ECGenParameterSpec(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
