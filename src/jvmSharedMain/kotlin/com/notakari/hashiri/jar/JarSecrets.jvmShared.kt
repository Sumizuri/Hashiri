package com.notakari.hashiri.jar

import java.math.BigInteger
import java.security.GeneralSecurityException
import java.security.Key
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.spec.AlgorithmParameterSpec
import java.security.spec.ECGenParameterSpec
import java.security.spec.MGF1ParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.RSAPublicKeySpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.PSource
import javax.crypto.spec.SecretKeySpec

internal actual object JarSecrets {
    private val random = SecureRandom()

    actual fun run(job: String, name: String, parts: List<ByteArray?>): ByteArray = try {
        when (job) {
            "random" -> ByteArray(number(parts[0])).also(random::nextBytes)
            "knows" -> ByteArray(0).also { Cipher.getInstance(name) }
            "encrypt" -> cipher(Cipher.ENCRYPT_MODE, name, parts)
            "decrypt" -> cipher(Cipher.DECRYPT_MODE, name, parts)
            "knowsMac" -> ByteArray(0).also { Mac.getInstance(name) }
            "mac" -> Mac.getInstance(name).run {
                init(SecretKeySpec(parts[0]!!, name))
                doFinal(parts[1]!!)
            }
            "stretch" -> stretch(name, parts)
            "certificate" -> certificate(parts[0]!!).encoded
            "certificateKey" -> certificate(parts[0]!!).publicKey.encoded
            "certificateKind" -> certificate(parts[0]!!).publicKey.algorithm.encodeToByteArray()
            "certificatePart" -> certificate(parts[0]!!).getExtensionValue(name) ?: ByteArray(0)
            else -> pairs(job, name, parts)
        }
    } catch (failed: GeneralSecurityException) {
        throw SecretFailure(failed.javaClass.name, failed.message.orEmpty())
    }

    private fun pairs(job: String, name: String, parts: List<ByteArray?>): ByteArray = when (job) {
        "pair" -> pair(name, parts[0]!!.decodeToString())
        "readOpen" -> open(name, parts[0]!!).encoded
        "readHidden" -> hidden(name, parts[0]!!).encoded
        "rsaOpen" -> KeyFactory.getInstance("RSA").generatePublic(RSAPublicKeySpec(BigInteger(parts[0]!!), BigInteger(parts[1]!!))).encoded
        "sign" -> Signature.getInstance(name).run {
            initSign(hidden(signedWith(name), parts[0]!!))
            update(parts[1]!!)
            sign()
        }
        "verify" -> Signature.getInstance(name).run {
            initVerify(open(signedWith(name), parts[0]!!))
            update(parts[1]!!)
            byteArrayOf(if (verify(parts[2]!!)) 1 else 0)
        }
        "agree" -> KeyAgreement.getInstance(name).run {
            val kind = if (name.startsWith("EC")) "EC" else name
            init(hidden(kind, parts[0]!!))
            doPhase(open(kind, parts[1]!!), true)
            generateSecret()
        }
        else -> error("$job is not known")
    }

    private fun number(from: ByteArray?): Int = from!!.decodeToString().toInt()

    private fun certificate(packed: ByteArray): X509Certificate =
        CertificateFactory.getInstance("X.509").generateCertificate(packed.inputStream()) as X509Certificate

    private fun open(kind: String, packed: ByteArray): PublicKey = KeyFactory.getInstance(kind).generatePublic(X509EncodedKeySpec(packed))

    private fun hidden(kind: String, packed: ByteArray): Key = KeyFactory.getInstance(kind).generatePrivate(PKCS8EncodedKeySpec(packed))

    private fun Signature.initSign(key: Key) = initSign(key as java.security.PrivateKey)

    private fun signedWith(name: String): String = when {
        name.endsWith("ECDSA", ignoreCase = true) -> "EC"
        name.startsWith("Ed", ignoreCase = true) -> name
        name.endsWith("DSA", ignoreCase = true) && !name.contains("EC") -> "DSA"
        else -> "RSA"
    }

    // The size of the open key in two bytes, then both keys.
    private fun pair(name: String, size: String): ByteArray {
        val maker = KeyPairGenerator.getInstance(name)
        if (name == "EC") maker.initialize(ECGenParameterSpec(size)) else size.toIntOrNull()?.let(maker::initialize)
        val made = maker.generateKeyPair()
        val open = made.public.encoded
        return byteArrayOf((open.size shr 8).toByte(), open.size.toByte()) + open + made.private.encoded
    }

    private fun cipher(mode: Int, name: String, parts: List<ByteArray?>): ByteArray {
        val (packed, iv, beside, more) = parts
        val kind = name.substringBefore('/').trim()
        val rsa = kind.equals("RSA", ignoreCase = true)
        val key = if (rsa) rsaKey(packed!!) else SecretKeySpec(packed!!, kind)
        val with: AlgorithmParameterSpec? = when {
            rsa && more!!.isNotEmpty() -> {
                val (digest, mask) = more.decodeToString().split(' ')
                OAEPParameterSpec(digest, "MGF1", MGF1ParameterSpec(mask), PSource.PSpecified.DEFAULT)
            }
            iv == null -> null
            name.contains("GCM", ignoreCase = true) -> GCMParameterSpec(more!!.decodeToString().toIntOrNull() ?: 128, iv)
            else -> IvParameterSpec(iv)
        }
        val cipher = Cipher.getInstance(name)
        if (with == null) cipher.init(mode, key) else cipher.init(mode, key, with)
        if (beside!!.isNotEmpty()) cipher.updateAAD(beside)
        return cipher.doFinal(parts[4]!!)
    }

    private fun rsaKey(packed: ByteArray): Key = try {
        open("RSA", packed)
    } catch (_: GeneralSecurityException) {
        hidden("RSA", packed)
    }

    private fun stretch(name: String, parts: List<ByteArray?>): ByteArray {
        val password = parts[0]!!.decodeToString().toCharArray()
        val spec = PBEKeySpec(password, parts[1] ?: ByteArray(8), number(parts[2]), number(parts[3]))
        return SecretKeyFactory.getInstance(name).generateSecret(spec).encoded
    }
}
