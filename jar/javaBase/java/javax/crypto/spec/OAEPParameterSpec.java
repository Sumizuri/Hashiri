package javax.crypto.spec;

import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.MGF1ParameterSpec;

public class OAEPParameterSpec implements AlgorithmParameterSpec {
    private final String digest;
    private final String mask;
    private final AlgorithmParameterSpec maskBy;
    private final PSource source;

    public OAEPParameterSpec(String digest, String mask, AlgorithmParameterSpec maskBy, PSource source) {
        this.digest = digest;
        this.mask = mask;
        this.maskBy = maskBy;
        this.source = source;
    }

    public String getDigestAlgorithm() {
        return digest;
    }

    public String getMGFAlgorithm() {
        return mask;
    }

    public AlgorithmParameterSpec getMGFParameters() {
        return maskBy;
    }

    public PSource getPSource() {
        return source;
    }

    public String words() {
        return digest + " " + (maskBy instanceof MGF1ParameterSpec ? ((MGF1ParameterSpec) maskBy).getDigestAlgorithm() : "SHA-1");
    }
}
