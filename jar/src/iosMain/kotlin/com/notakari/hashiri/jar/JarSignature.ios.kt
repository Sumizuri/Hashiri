package com.notakari.hashiri.jar

import com.notakari.hashiri.toData
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ptr
import platform.CoreFoundation.CFDataRef
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRetain
import platform.Security.SecKeyCreateWithData
import platform.Security.SecKeyVerifySignature
import platform.Security.kSecAttrKeyClass
import platform.Security.kSecAttrKeyClassPublic
import platform.Security.kSecAttrKeyType
import platform.Security.kSecAttrKeyTypeECSECPrimeRandom
import platform.Security.kSecAttrKeyTypeRSA
import platform.Security.kSecKeyAlgorithmECDSASignatureMessageX962SHA256
import platform.Security.kSecKeyAlgorithmECDSASignatureMessageX962SHA384
import platform.Security.kSecKeyAlgorithmECDSASignatureMessageX962SHA512
import platform.Security.kSecKeyAlgorithmRSASignatureMessagePKCS1v15SHA256
import platform.Security.kSecKeyAlgorithmRSASignatureMessagePKCS1v15SHA384
import platform.Security.kSecKeyAlgorithmRSASignatureMessagePKCS1v15SHA512

@OptIn(ExperimentalForeignApi::class)
internal actual fun signatureFits(
    rsa: Boolean,
    digest: String,
    wrappedKey: ByteArray,
    bareKey: ByteArray,
    signed: ByteArray,
    signature: ByteArray,
): Boolean {
    val algorithm = when (digest) {
        "SHA-256" -> if (rsa) kSecKeyAlgorithmRSASignatureMessagePKCS1v15SHA256 else kSecKeyAlgorithmECDSASignatureMessageX962SHA256
        "SHA-384" -> if (rsa) kSecKeyAlgorithmRSASignatureMessagePKCS1v15SHA384 else kSecKeyAlgorithmECDSASignatureMessageX962SHA384
        "SHA-512" -> if (rsa) kSecKeyAlgorithmRSASignatureMessagePKCS1v15SHA512 else kSecKeyAlgorithmECDSASignatureMessageX962SHA512
        else -> return false
    }
    val about = CFDictionaryCreateMutable(null, 0, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)
    CFDictionaryAddValue(about, kSecAttrKeyType, if (rsa) kSecAttrKeyTypeRSA else kSecAttrKeyTypeECSECPrimeRandom)
    CFDictionaryAddValue(about, kSecAttrKeyClass, kSecAttrKeyClassPublic)
    val key = withData(bareKey) { SecKeyCreateWithData(it, about, null) }
    CFRelease(about)
    if (key == null) return false
    return try {
        withData(signed) { text -> withData(signature) { SecKeyVerifySignature(key, algorithm, text, it, null) } }
    } finally {
        CFRelease(key)
    }
}

@OptIn(ExperimentalForeignApi::class)
private inline fun <T> withData(bytes: ByteArray, use: (CFDataRef?) -> T): T {
    @Suppress("UNCHECKED_CAST")
    val data = CFBridgingRetain(bytes.toData()) as CFDataRef?
    return try {
        use(data)
    } finally {
        CFRelease(data)
    }
}
