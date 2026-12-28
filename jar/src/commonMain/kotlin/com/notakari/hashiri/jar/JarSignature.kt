package com.notakari.hashiri.jar

import com.notakari.hashiri.runtime.SourceLoadException

// Why a JAR was not started.
public enum class JarRefusal {
    // Nobody signed it.
    Unsigned,

    // It was changed after it was signed, it is damaged, or its signature can not be checked.
    Changed,

    // It is signed, but not by a key the app trusts.
    OtherSigner,
}

public class JarRefusedException(public val reason: JarRefusal, message: String) : SourceLoadException(message, null)

// Tells who signed a JAR, and makes sure nothing in it was changed since.
public object JarSignature {
    private const val MostSigners = 10
    private const val SignedData = "1.2.840.113549.1.7.2"
    private const val PlainData = "1.2.840.113549.1.7.1"
    private const val KindOfContent = "1.2.840.113549.1.9.3"
    private const val DigestOfContent = "1.2.840.113549.1.9.4"
    private const val RsaKey = "1.2.840.113549.1.1.1"
    private const val EcKey = "1.2.840.10045.2.1"
    private val Digests = mapOf("2.16.840.1.101.3.4.2.1" to "SHA-256", "2.16.840.1.101.3.4.2.2" to "SHA-384", "2.16.840.1.101.3.4.2.3" to "SHA-512")
    private val Blocks = setOf("RSA", "EC", "DSA")

    // The SHA-256 fingerprints of the certificates that signed the whole JAR, in small letters without colons.
    public fun signers(jar: ByteArray): Set<String> = guarded { signers(ZipReader(jar)) }

    // Throws unless one of the trusted fingerprints signed the whole JAR.
    internal fun check(jar: ByteArray, trusted: Set<String>) {
        val found = signers(jar)
        if (trusted.none { plain(it) in found }) throw JarRefusedException(JarRefusal.OtherSigner, "this extension is signed by a key that is not trusted: ${found.joinToString()}")
    }

    private fun plain(fingerprint: String): String = fingerprint.filter { it != ':' && !it.isWhitespace() }.lowercase()

    // Anything odd in a file from outside means it can not be trusted.
    private inline fun <T> guarded(block: () -> T): T = try {
        block()
    } catch (error: JarRefusedException) {
        throw error
    } catch (error: Exception) {
        throw JarRefusedException(JarRefusal.Changed, "the signature could not be checked: ${error.message}")
    }

    private fun signers(jar: ZipReader): Set<String> {
        val notes = jar.names.filter { inMeta(it) && it.uppercase().endsWith(".SF") }
        val list = jar.read("META-INF/MANIFEST.MF")
        if (notes.isEmpty() || list == null) throw JarRefusedException(JarRefusal.Unsigned, "nobody signed this extension")
        require(notes.size <= MostSigners) { "too many signatures" }
        val found = notes.mapTo(LinkedHashSet()) { signerOf(jar, it, list) }
        checkFiles(jar, JarManifest.read(list))
        return found
    }

    private fun signerOf(jar: ZipReader, noteName: String, list: ByteArray): String {
        val note = jar.read(noteName) ?: changed("$noteName is missing")
        val base = noteName.substringBeforeLast('.')
        val block = jar.names.firstOrNull { it.substringBeforeLast('.') == base && it.substringAfterLast('.').uppercase() in Blocks }
            ?: throw JarRefusedException(JarRefusal.Unsigned, "the signature of this extension is missing")
        val signer = signerOf(Der.read(jar.read(block) ?: changed("$block is missing")), note)
        val words = JarManifest.read(note).main
        if ("signature-version" !in words) changed("the signed note is not one")
        if (!JarManifest.fits(words, "Digest-Manifest", list)) changed("the list of files was changed after signing")
        return signer
    }

    // Every file has to be in the signed list, so nothing can be added either.
    private fun checkFiles(jar: ZipReader, list: JarManifest) {
        for (name in jar.names) {
            if (name.endsWith("/") || isSignature(name)) continue
            val words = list.files[name] ?: changed("$name was added after signing")
            if (!JarManifest.fits(words, "Digest", jar.read(name) ?: changed("$name is missing"))) changed("$name was changed after signing")
        }
        list.files.keys.firstOrNull { !it.endsWith("/") && it !in jar.names }?.let { changed("$it was taken out after signing") }
    }

    private fun inMeta(name: String): Boolean = name.startsWith("META-INF/", ignoreCase = true) && name.count { it == '/' } == 1

    private fun isSignature(name: String): Boolean =
        inMeta(name) && (name.uppercase() == "META-INF/MANIFEST.MF" || name.substringAfterLast('.').uppercase().let { it == "SF" || it in Blocks })

    // Finds the certificate that belongs to the signature, checks the signature with it and gives its fingerprint.
    private fun signerOf(block: Der, note: ByteArray): String {
        val (kind, holder) = block.expect(Der.Sequence).parts
        require(kind.id == SignedData) { "the signature is of an unknown kind" }
        val data = holder.expect(Der.First).parts.first().expect(Der.Sequence).parts
        val certificates = data.first { it.tag == Der.First }.parts
        val info = data.last().expect(Der.Group).parts.single().expect(Der.Sequence).parts
        val (issuer, serial) = info[1].expect(Der.Sequence).parts.map { it.whole }
        val certificate = certificates.map { it to Certificate(it) }.firstOrNull { (_, about) -> about.issuer.contentEquals(issuer) && about.serial.contentEquals(serial) }
            ?: changed("the certificate of the signature is missing")
        val digest = Digests[info[2].parts.first().id] ?: changed("the signature uses a method that is too old or unknown")
        val attributes = info[3].takeIf { it.tag == Der.First }
        val signature = info[if (attributes == null) 4 else 5].expect(Der.Octets).content
        val signed = if (attributes == null) note else attributesOver(attributes, digest, note)
        val key = certificate.second.key
        val rsa = when (key.parts.first().parts.first().id) {
            RsaKey -> true
            EcKey -> false
            else -> changed("the signature uses a kind of key that is not known")
        }
        if (!signatureFits(rsa, digest, key.whole, key.parts[1].expect(Der.Bits).content.drop(1).toByteArray(), signed, signature)) changed("the signature does not fit")
        return JarSystem.digest("SHA-256", certificate.first.whole).toHexString()
    }

    // Some tools sign a few words about the note instead of the note itself.
    private fun attributesOver(attributes: Der, digest: String, note: ByteArray): ByteArray {
        val words = attributes.parts.map { it.parts }.groupBy({ it[0].id }, { it[1].parts.single() })
        require(words[KindOfContent]?.single()?.id == PlainData) { "the signature is about something else" }
        if (words[DigestOfContent]?.single()?.content?.contentEquals(JarSystem.digest(digest, note)) != true) changed("the signed note was changed")
        return attributes.whole.also { it[0] = Der.Group.toByte() }
    }

    private fun changed(why: String): Nothing = throw JarRefusedException(JarRefusal.Changed, why)

    private class Certificate(der: Der) {
        private val body = der.expect(Der.Sequence).parts.first().parts.let { if (it.first().tag == Der.First) it.drop(1) else it }
        val serial = body[0].expect(Der.Number).whole
        val issuer = body[2].whole
        val key = body[5].expect(Der.Sequence)
    }
}

// Checks a signature with a public key, given both with and without the wrapping that names its kind.
internal expect fun signatureFits(rsa: Boolean, digest: String, wrappedKey: ByteArray, bareKey: ByteArray, signed: ByteArray, signature: ByteArray): Boolean
