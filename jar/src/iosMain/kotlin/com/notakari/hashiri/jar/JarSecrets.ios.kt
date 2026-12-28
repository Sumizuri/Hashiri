package com.notakari.hashiri.jar

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.alloc
import kotlinx.cinterop.ptr
import kotlinx.cinterop.refTo
import kotlinx.cinterop.value
import platform.CoreCrypto.CCCrypt
import platform.CoreCrypto.CCHmac
import platform.CoreCrypto.CCKeyDerivationPBKDF
import platform.CoreCrypto.kCCAlgorithmAES
import platform.CoreCrypto.kCCAlgorithm3DES
import platform.CoreCrypto.kCCAlgorithmDES
import platform.CoreCrypto.kCCDecrypt
import platform.CoreCrypto.kCCEncrypt
import platform.CoreCrypto.kCCHmacAlgMD5
import platform.CoreCrypto.kCCHmacAlgSHA1
import platform.CoreCrypto.kCCHmacAlgSHA256
import platform.CoreCrypto.kCCHmacAlgSHA384
import platform.CoreCrypto.kCCHmacAlgSHA512
import platform.CoreCrypto.kCCOptionECBMode
import platform.CoreCrypto.kCCPBKDF2
import platform.CoreCrypto.kCCPRFHmacAlgSHA1
import platform.CoreCrypto.kCCPRFHmacAlgSHA256
import platform.CoreCrypto.kCCPRFHmacAlgSHA512
import platform.CoreCrypto.kCCSuccess
import platform.Security.SecRandomCopyBytes
import platform.Security.kSecRandomDefault
import platform.posix.size_tVar

// AES, DES, HMAC and password keys, and what is asked about certificates.
@OptIn(ExperimentalForeignApi::class)
internal actual object JarSecrets {
    private const val NoCipher = "java.security.NoSuchAlgorithmException"

    actual fun run(job: String, name: String, parts: List<ByteArray?>): ByteArray = when (job) {
        "random" -> random(number(parts[0]))
        "knows" -> ByteArray(0).also { if (isRsa(name)) KeyPairs.padding(name, "SHA-1 SHA-1") else shape(name) }
        "encrypt" -> cipher(true, name, parts)
        "decrypt" -> cipher(false, name, parts)
        "knowsMac" -> ByteArray(0).also { hmac(name) }
        "mac" -> mac(name, parts[0]!!, parts[1]!!)
        "stretch" -> stretch(name, parts)
        "certificate" -> parts[0]!!
        "certificateKey" -> KeyForms.certificateKey(parts[0]!!)
        "certificateKind" -> (if (KeyForms.isRsa(KeyForms.certificateKey(parts[0]!!))) "RSA" else "EC").encodeToByteArray()
        "certificatePart" -> KeyForms.certificatePart(parts[0]!!, name) ?: ByteArray(0)
        "pair" -> KeyPairs.make(name, parts[0]!!.decodeToString())
        "readOpen", "readHidden" -> KeyPairs.check(parts[0]!!)
        "rsaOpen" -> KeyForms.openFrom(parts[0]!!, parts[1]!!)
        "sign" -> KeyPairs.sign(name, parts[0]!!, parts[1]!!)
        "verify" -> byteArrayOf(if (KeyPairs.verify(name, parts[0]!!, parts[1]!!, parts[2]!!)) 1 else 0)
        "agree" -> KeyPairs.agree(name, parts[0]!!, parts[1]!!)
        else -> throw SecretFailure(NoCipher, "$name is not available on iPhone")
    }

    private fun isRsa(name: String): Boolean = name.substringBefore('/').trim().equals("RSA", ignoreCase = true)

    private fun number(from: ByteArray?): Int = from!!.decodeToString().toInt()

    private fun random(count: Int): ByteArray = ByteArray(count).also {
        if (count > 0) check(SecRandomCopyBytes(kSecRandomDefault, count.convert(), it.refTo(0)) == 0) { "no random bytes" }
    }

    private class Shape(val kind: UInt, val block: Int, val way: String, val padded: Boolean)

    private fun shape(name: String): Shape {
        val words = name.uppercase().split('/')
        val way = words.getOrElse(1) { "ECB" }
        val padding = words.getOrElse(2) { "PKCS5PADDING" }
        val shape = when (words[0]) {
            "AES" -> Shape(kCCAlgorithmAES, 16, way, padding != "NOPADDING")
            "DES" -> Shape(kCCAlgorithmDES, 8, way, padding != "NOPADDING")
            "DESEDE" -> Shape(kCCAlgorithm3DES, 8, way, padding != "NOPADDING")
            else -> null
        }
        if (shape == null || way !in setOf("ECB", "CBC", "CTR", "GCM")) throw SecretFailure(NoCipher, "Cannot find any provider supporting $name")
        return shape
    }

    private fun cipher(hides: Boolean, name: String, parts: List<ByteArray?>): ByteArray {
        if (isRsa(name)) return KeyPairs.cipher(hides, name, parts[0]!!, parts[3]?.decodeToString().orEmpty(), parts[4]!!)
        val shape = shape(name)
        val key = parts[0]!!
        val text = parts[4]!!
        val each = { block: ByteArray -> blocks(true, shape, key, null, block) }
        return when (shape.way) {
            "CTR" -> BlockModes.counted(each, parts[1]!!, text)
            "GCM" -> BlockModes.sealed(each, hides, parts[1]!!, parts[2]!!, (parts[3]!!.decodeToString().toIntOrNull() ?: 128) / 8, text)
            else -> padded(hides, shape, key, parts[1], text)
        }
    }

    private fun padded(hides: Boolean, shape: Shape, key: ByteArray, iv: ByteArray?, text: ByteArray): ByteArray {
        if (hides) {
            val more = if (shape.padded) shape.block - text.size % shape.block else 0
            return blocks(true, shape, key, iv, text + ByteArray(more) { more.toByte() })
        }
        val plain = blocks(false, shape, key, iv, text)
        if (!shape.padded || plain.isEmpty()) return plain
        val more = plain.last().toInt()
        val fits = more in 1..shape.block && more <= plain.size && plain.takeLast(more).all { it.toInt() == more }
        if (!fits) throw SecretFailure("javax.crypto.BadPaddingException", "Given final block not properly padded")
        return plain.copyOf(plain.size - more)
    }

    // Whole blocks without padding, one after another or chained.
    private fun blocks(hides: Boolean, shape: Shape, key: ByteArray, iv: ByteArray?, text: ByteArray): ByteArray {
        if (text.isEmpty()) return text
        if (text.size % shape.block != 0) {
            throw SecretFailure("javax.crypto.IllegalBlockSizeException", "Input length must be multiple of ${shape.block}")
        }
        val out = ByteArray(text.size + shape.block)
        val state = memScoped {
            val count = alloc<size_tVar>()
            val way = if (hides) kCCEncrypt else kCCDecrypt
            val options = if (iv == null) kCCOptionECBMode else 0u
            val done = CCCrypt(
                way, shape.kind, options, key.refTo(0), key.size.convert(), iv?.refTo(0),
                text.refTo(0), text.size.convert(), out.refTo(0), out.size.convert(), count.ptr,
            )
            if (done == kCCSuccess) count.value.toInt() else -1
        }
        if (state < 0) throw SecretFailure("java.security.InvalidKeyException", "the key does not fit")
        return out.copyOf(state)
    }

    private fun hmac(name: String): Pair<UInt, Int> = when (name.uppercase().removePrefix("HMAC").removePrefix("SHA").removePrefix("-")) {
        "MD5" -> kCCHmacAlgMD5 to 16
        "1" -> kCCHmacAlgSHA1 to 20
        "256" -> kCCHmacAlgSHA256 to 32
        "384" -> kCCHmacAlgSHA384 to 48
        "512" -> kCCHmacAlgSHA512 to 64
        else -> throw SecretFailure(NoCipher, "Algorithm $name not available")
    }

    private fun mac(name: String, key: ByteArray, text: ByteArray): ByteArray {
        val (kind, size) = hmac(name)
        val out = ByteArray(size)
        CCHmac(kind, key.refTo(0), key.size.convert(), if (text.isEmpty()) null else text.refTo(0), text.size.convert(), out.refTo(0))
        return out
    }

    private fun stretch(name: String, parts: List<ByteArray?>): ByteArray {
        val by = when (name.uppercase()) {
            "PBKDF2WITHHMACSHA1" -> kCCPRFHmacAlgSHA1
            "PBKDF2WITHHMACSHA256" -> kCCPRFHmacAlgSHA256
            "PBKDF2WITHHMACSHA512" -> kCCPRFHmacAlgSHA512
            else -> throw SecretFailure(NoCipher, "$name SecretKeyFactory not available")
        }
        val password = parts[0]!!.decodeToString()
        val salt = parts[1]!!.asUByteArray()
        val out = UByteArray(number(parts[3]) / 8)
        val size = parts[0]!!.size
        CCKeyDerivationPBKDF(
            kCCPBKDF2, password, size.convert(), salt.refTo(0), salt.size.convert(), by, number(parts[2]).convert(), out.refTo(0), out.size.convert(),
        )
        return out.asByteArray()
    }
}
