package com.notakari.hashiri.jar

import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

internal actual fun signatureFits(
    rsa: Boolean,
    digest: String,
    wrappedKey: ByteArray,
    bareKey: ByteArray,
    signed: ByteArray,
    signature: ByteArray,
): Boolean {
    val key = KeyFactory.getInstance(if (rsa) "RSA" else "EC").generatePublic(X509EncodedKeySpec(wrappedKey))
    return Signature.getInstance(digest.replace("-", "") + if (rsa) "withRSA" else "withECDSA").run {
        initVerify(key)
        update(signed)
        verify(signature)
    }
}
