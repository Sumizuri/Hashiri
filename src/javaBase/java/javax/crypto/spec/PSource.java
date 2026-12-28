package javax.crypto.spec;

public class PSource {
    private final String name;

    protected PSource(String name) {
        this.name = name;
    }

    public String getAlgorithm() {
        return name;
    }

    public static final class PSpecified extends PSource {
        public static final PSpecified DEFAULT = new PSpecified(new byte[0]);
        private final byte[] value;

        public PSpecified(byte[] value) {
            super("PSpecified");
            this.value = value;
        }

        public byte[] getValue() {
            return value;
        }
    }
}
