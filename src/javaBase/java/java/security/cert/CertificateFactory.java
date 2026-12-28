package java.security.cert;

import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.security.Secret;
import java.security.spec.X509EncodedKeySpec;

public class CertificateFactory {
    private CertificateFactory() {
    }

    public static final CertificateFactory getInstance(String kind) throws CertificateException {
        return new CertificateFactory();
    }

    public final Certificate generateCertificate(InputStream from) throws CertificateException {
        try {
            return new Read(Secret.run("certificate", "", from.readAllBytes()));
        } catch (IOException | GeneralSecurityException wrong) {
            throw new CertificateException(wrong);
        }
    }

    private static final class Read extends X509Certificate {
        private final byte[] packed;

        Read(byte[] packed) {
            this.packed = packed;
        }

        public byte[] getEncoded() {
            return packed.clone();
        }

        public PublicKey getPublicKey() {
            byte[] key = Secret.sure("certificateKey", "", packed);
            try {
                return KeyFactory.getInstance(new String(Secret.sure("certificateKind", "", packed))).generatePublic(new X509EncodedKeySpec(key));
            } catch (GeneralSecurityException wrong) {
                throw new IllegalStateException(wrong);
            }
        }

        public byte[] getExtensionValue(String id) {
            byte[] found = Secret.sure("certificatePart", id, packed);
            return found.length == 0 ? null : found;
        }
    }
}
