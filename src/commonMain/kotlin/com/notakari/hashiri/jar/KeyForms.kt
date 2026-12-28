package com.notakari.hashiri.jar

// Keys the way Java packs them, taken apart and put together for systems that only take the bare numbers.
internal object KeyForms {
    private const val Rsa = "1.2.840.113549.1.1.1"
    private const val Curve = "1.2.840.10045.2.1"

    private val curves = mapOf(
        "1.2.840.10045.3.1.7" to 32,
        "1.3.132.0.34" to 48,
        "1.3.132.0.35" to 66,
    )

    // What a curve is called in Java, with the size of its numbers in bits.
    fun curveBits(name: String): Int? = when (name.lowercase()) {
        "secp256r1", "prime256v1", "p-256", "256" -> 256
        "secp384r1", "p-384", "384" -> 384
        "secp521r1", "p-521", "521" -> 521
        else -> null
    }

    // RSA or EC, for an open key or a hidden one.
    fun isRsa(packed: ByteArray): Boolean = when (val id = head(packed).parts[0].id) {
        Rsa -> true
        Curve -> false
        else -> error("a key of the kind $id is not known here")
    }

    // An open key starts with the kind, a hidden one with a version number before it.
    fun isOpen(packed: ByteArray): Boolean = Der.read(packed).parts[0].tag == Der.Sequence

    private fun head(packed: ByteArray): Der = Der.read(packed).parts.let { if (it[0].tag == Der.Sequence) it[0] else it[1] }

    fun bareOpen(packed: ByteArray): ByteArray = Der.read(packed).parts[1].expect(Der.Bits).content.drop(1).toByteArray()

    // For a curve this is the point and then the secret number, which needs the point to be in the packed key.
    fun bareHidden(packed: ByteArray): ByteArray {
        val inside = Der.read(packed).parts[2].expect(Der.Octets).content
        if (isRsa(packed)) return inside
        val size = curves[head(packed).parts[1].id] ?: error("this curve is not known here")
        val parts = Der.read(inside).parts
        val point = parts.firstOrNull { it.tag == Der.First + 1 } ?: error("a hidden key without its open half can not be used here")
        return point.parts[0].content.drop(1).toByteArray() + fitted(parts[1].content, size)
    }

    fun packedOpen(rsa: Boolean, bare: ByteArray): ByteArray = pack(Der.Sequence, kind(rsa, (bare.size - 1) / 2) + pack(Der.Bits, byteArrayOf(0) + bare))

    fun packedHidden(rsa: Boolean, bare: ByteArray): ByteArray {
        val size = bare.size / 3
        val inside = if (rsa) {
            bare
        } else {
            val point = bare.copyOf(bare.size - size)
            val beside = pack(Der.First + 1, pack(Der.Bits, byteArrayOf(0) + point))
            pack(Der.Sequence, pack(Der.Number, byteArrayOf(1)) + pack(Der.Octets, bare.copyOfRange(bare.size - size, bare.size)) + beside)
        }
        return pack(Der.Sequence, pack(Der.Number, byteArrayOf(0)) + kind(rsa, size) + pack(Der.Octets, inside))
    }

    fun openFrom(modulus: ByteArray, exponent: ByteArray): ByteArray =
        packedOpen(true, pack(Der.Sequence, pack(Der.Number, modulus) + pack(Der.Number, exponent)))

    // The open key inside a certificate, still packed.
    fun certificateKey(certificate: ByteArray): ByteArray = inner(certificate).first { it.tag == Der.Sequence && it.parts.getOrNull(1)?.tag == Der.Bits }.whole

    // One extra of a certificate by its number, with the wrapping Java leaves around it.
    fun certificatePart(certificate: ByteArray, id: String): ByteArray? {
        val extras = inner(certificate).firstOrNull { it.tag == Der.First + 3 }?.parts?.firstOrNull()?.parts.orEmpty()
        return extras.firstOrNull { it.parts[0].id == id }?.parts?.last()?.whole
    }

    private fun inner(certificate: ByteArray): List<Der> = Der.read(certificate).parts[0].parts

    private fun kind(rsa: Boolean, size: Int): ByteArray {
        if (rsa) return pack(Der.Sequence, name(Rsa) + byteArrayOf(5, 0))
        val curve = curves.entries.firstOrNull { it.value == size }?.key ?: error("this curve is not known here")
        return pack(Der.Sequence, name(Curve) + name(curve))
    }

    private fun name(id: String): ByteArray {
        val numbers = id.split('.').map { it.toInt() }
        val all = listOf(numbers[0] * 40 + numbers[1]) + numbers.drop(2)
        return pack(Der.ObjectId, all.flatMap(::spread).toByteArray())
    }

    private fun spread(number: Int): List<Byte> {
        val groups = generateSequence(number) { (it ushr 7).takeIf { rest -> rest > 0 } }.map { it and 127 }.toList().asReversed()
        return groups.mapIndexed { at, group -> (if (at < groups.lastIndex) group or 128 else group).toByte() }
    }

    private fun fitted(number: ByteArray, size: Int): ByteArray =
        if (number.size >= size) number.copyOfRange(number.size - size, number.size) else ByteArray(size - number.size) + number

    private fun pack(tag: Int, content: ByteArray): ByteArray {
        val size = content.size
        val length = when {
            size < 128 -> byteArrayOf(size.toByte())
            size < 256 -> byteArrayOf(0x81.toByte(), size.toByte())
            else -> byteArrayOf(0x82.toByte(), (size shr 8).toByte(), size.toByte())
        }
        return byteArrayOf(tag.toByte()) + length + content
    }
}
