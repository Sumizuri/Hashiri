package com.notakari.hashiri.jar

import com.notakari.hashiri.toData
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import platform.CoreFoundation.CFDataGetBytePtr
import platform.CoreFoundation.CFDataGetLength
import platform.CoreFoundation.CFDataRef
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFStringRef
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSNumber
import platform.Security.SecKeyCopyExternalRepresentation
import platform.Security.SecKeyCopyKeyExchangeResult
import platform.Security.SecKeyCopyPublicKey
import platform.Security.SecKeyCreateDecryptedData
import platform.Security.SecKeyCreateEncryptedData
import platform.Security.SecKeyCreateRandomKey
import platform.Security.SecKeyCreateSignature
import platform.Security.SecKeyCreateWithData
import platform.Security.SecKeyRef
import platform.Security.SecKeyVerifySignature
import platform.Security.kSecAttrKeyClass
import platform.Security.kSecAttrKeyClassPrivate
import platform.Security.kSecAttrKeyClassPublic
import platform.Security.kSecAttrKeySizeInBits
import platform.Security.kSecAttrKeyType
import platform.Security.kSecAttrKeyTypeECSECPrimeRandom
import platform.Security.kSecAttrKeyTypeRSA
import platform.Security.kSecKeyAlgorithmECDHKeyExchangeStandard
import platform.Security.kSecKeyAlgorithmECDSASignatureMessageX962SHA1
import platform.Security.kSecKeyAlgorithmECDSASignatureMessageX962SHA256
import platform.Security.kSecKeyAlgorithmECDSASignatureMessageX962SHA384
import platform.Security.kSecKeyAlgorithmECDSASignatureMessageX962SHA512
import platform.Security.kSecKeyAlgorithmRSAEncryptionOAEPSHA1
import platform.Security.kSecKeyAlgorithmRSAEncryptionOAEPSHA256
import platform.Security.kSecKeyAlgorithmRSAEncryptionOAEPSHA384
import platform.Security.kSecKeyAlgorithmRSAEncryptionOAEPSHA512
import platform.Security.kSecKeyAlgorithmRSAEncryptionPKCS1
import platform.Security.kSecKeyAlgorithmRSAEncryptionRaw
import platform.Security.kSecKeyAlgorithmRSASignatureMessagePKCS1v15SHA1
import platform.Security.kSecKeyAlgorithmRSASignatureMessagePKCS1v15SHA256
import platform.Security.kSecKeyAlgorithmRSASignatureMessagePKCS1v15SHA384
import platform.Security.kSecKeyAlgorithmRSASignatureMessagePKCS1v15SHA512
import platform.posix.memcpy

// Work with an open and a hidden key, done by the security part of iPhone. It knows RSA and the three common curves.
@OptIn(ExperimentalForeignApi::class)
internal object KeyPairs {
    private const val NoKind = "java.security.NoSuchAlgorithmException"
    private const val BadKey = "java.security.InvalidKeyException"

    fun make(name: String, size: String): ByteArray {
        val rsa = kind(name)
        val bits = if (rsa) size.toIntOrNull() ?: 2048 else KeyForms.curveBits(size.ifEmpty { "256" }) ?: throw SecretFailure(NoKind, "the curve $size is not available on iPhone")
        val hidden = about(rsa, null, bits) { SecKeyCreateRandomKey(it, null) } ?: throw SecretFailure(BadKey, "no key was made")
        return use(hidden) {
            val open = KeyForms.packedOpen(rsa, use(SecKeyCopyPublicKey(hidden)) { bare(it) })
            byteArrayOf((open.size shr 8).toByte(), open.size.toByte()) + open + KeyForms.packedHidden(rsa, bare(hidden))
        }
    }

    // A key is only opened to see that it can be, and given back as it came.
    fun check(packed: ByteArray): ByteArray = use(key(packed)) { packed }

    fun sign(name: String, hidden: ByteArray, text: ByteArray): ByteArray =
        use(key(hidden)) { key -> data(text) { answer(SecKeyCreateSignature(key, signing(name), it, null), "java.security.SignatureException") } }

    fun verify(name: String, open: ByteArray, text: ByteArray, signature: ByteArray): Boolean =
        use(key(open)) { key -> data(text) { from -> data(signature) { SecKeyVerifySignature(key, signing(name), from, it, null) } } }

    fun agree(name: String, hidden: ByteArray, open: ByteArray): ByteArray {
        if (!name.startsWith("EC", ignoreCase = true)) throw SecretFailure(NoKind, "$name is not available on iPhone")
        return use(key(hidden)) { mine ->
            use(key(open)) { theirs ->
                about(false, null, null) { answer(SecKeyCopyKeyExchangeResult(mine, kSecKeyAlgorithmECDHKeyExchangeStandard, theirs, it, null), BadKey) }
            }
        }
    }

    // The words for the digest and the mask come with some paddings, and iPhone wants both to be the same.
    fun cipher(hides: Boolean, name: String, packed: ByteArray, digests: String, text: ByteArray): ByteArray {
        val algorithm = padding(name, digests)
        return use(key(packed)) { key ->
            data(text) {
                val made = if (hides) SecKeyCreateEncryptedData(key, algorithm, it, null) else SecKeyCreateDecryptedData(key, algorithm, it, null)
                answer(made, "javax.crypto.BadPaddingException")
            }
        }
    }

    fun padding(name: String, digests: String): CFStringRef? {
        val words = name.uppercase().split('/')
        val way = words.getOrElse(2) { "PKCS1PADDING" }
        if (way == "PKCS1PADDING") return kSecKeyAlgorithmRSAEncryptionPKCS1
        if (way == "NOPADDING") return kSecKeyAlgorithmRSAEncryptionRaw
        if (!way.startsWith("OAEP")) throw SecretFailure(NoKind, "Cannot find any provider supporting $name")
        val given = digests.split(' ').filter { it.isNotEmpty() }
        // Without words of its own Java hides the mask with SHA-1, whatever the name says.
        val digest = given.firstOrNull() ?: if (way == "OAEPPADDING") "SHA-1" else way.removePrefix("OAEPWITH").substringBefore("ANDMGF1")
        val mask = given.getOrNull(1) ?: "SHA-1"
        if (size(digest) != size(mask)) throw SecretFailure(NoKind, "$name with two different digests is not available on iPhone")
        return when (size(digest)) {
            "1" -> kSecKeyAlgorithmRSAEncryptionOAEPSHA1
            "256" -> kSecKeyAlgorithmRSAEncryptionOAEPSHA256
            "384" -> kSecKeyAlgorithmRSAEncryptionOAEPSHA384
            "512" -> kSecKeyAlgorithmRSAEncryptionOAEPSHA512
            else -> throw SecretFailure(NoKind, "$digest is not available on iPhone")
        }
    }

    private fun signing(name: String): CFStringRef? {
        val words = name.uppercase()
        val rsa = words.endsWith("WITHRSA")
        val found = if (!rsa && !words.endsWith("WITHECDSA")) null else when (size(words.substringBefore("WITH"))) {
            "1" -> if (rsa) kSecKeyAlgorithmRSASignatureMessagePKCS1v15SHA1 else kSecKeyAlgorithmECDSASignatureMessageX962SHA1
            "256" -> if (rsa) kSecKeyAlgorithmRSASignatureMessagePKCS1v15SHA256 else kSecKeyAlgorithmECDSASignatureMessageX962SHA256
            "384" -> if (rsa) kSecKeyAlgorithmRSASignatureMessagePKCS1v15SHA384 else kSecKeyAlgorithmECDSASignatureMessageX962SHA384
            "512" -> if (rsa) kSecKeyAlgorithmRSASignatureMessagePKCS1v15SHA512 else kSecKeyAlgorithmECDSASignatureMessageX962SHA512
            else -> null
        }
        return found ?: throw SecretFailure(NoKind, "$name Signature not available")
    }

    private fun size(digest: String): String = digest.uppercase().removePrefix("SHA").removePrefix("-")

    private fun kind(name: String): Boolean = when (name.uppercase()) {
        "RSA" -> true
        "EC" -> false
        else -> throw SecretFailure(NoKind, "$name KeyPairGenerator not available")
    }

    private fun key(packed: ByteArray): SecKeyRef {
        val made = try {
            val rsa = KeyForms.isRsa(packed)
            val open = KeyForms.isOpen(packed)
            val bare = if (open) KeyForms.bareOpen(packed) else KeyForms.bareHidden(packed)
            about(rsa, open, null) { how -> data(bare) { SecKeyCreateWithData(it, how, null) } }
        } catch (error: RuntimeException) {
            throw SecretFailure("java.security.spec.InvalidKeySpecException", error.message ?: "the key can not be read")
        }
        return made ?: throw SecretFailure(BadKey, "the key can not be used")
    }

    private fun bare(key: SecKeyRef?): ByteArray = answer(SecKeyCopyExternalRepresentation(key, null), BadKey)

    private fun answer(made: CFDataRef?, failure: String): ByteArray {
        if (made == null) throw SecretFailure(failure, "iPhone could not do it with this key")
        return try {
            val out = ByteArray(CFDataGetLength(made).toInt())
            if (out.isNotEmpty()) out.usePinned { memcpy(it.addressOf(0), CFDataGetBytePtr(made), CFDataGetLength(made).toULong()) }
            out
        } finally {
            CFRelease(made)
        }
    }

    private inline fun <T> use(key: SecKeyRef?, work: (SecKeyRef) -> T): T {
        if (key == null) throw SecretFailure(BadKey, "the key can not be used")
        return try {
            work(key)
        } finally {
            CFRelease(key)
        }
    }

    private inline fun <T> about(rsa: Boolean, open: Boolean?, bits: Int?, work: (CFDictionaryRef?) -> T): T {
        val about = CFDictionaryCreateMutable(null, 0, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)
        CFDictionaryAddValue(about, kSecAttrKeyType, if (rsa) kSecAttrKeyTypeRSA else kSecAttrKeyTypeECSECPrimeRandom)
        if (open != null) CFDictionaryAddValue(about, kSecAttrKeyClass, if (open) kSecAttrKeyClassPublic else kSecAttrKeyClassPrivate)
        val number = bits?.let { CFBridgingRetain(NSNumber(int = it)) }
        if (number != null) CFDictionaryAddValue(about, kSecAttrKeySizeInBits, number)
        return try {
            work(about)
        } finally {
            CFRelease(about)
            if (number != null) CFRelease(number)
        }
    }

    private inline fun <T> data(bytes: ByteArray, work: (CFDataRef?) -> T): T {
        @Suppress("UNCHECKED_CAST")
        val data = CFBridgingRetain(bytes.toData()) as CFDataRef?
        return try {
            work(data)
        } finally {
            CFRelease(data)
        }
    }
}
