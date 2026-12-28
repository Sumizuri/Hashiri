package com.notakari.hashiri.jar

// A picture as its size and its pixels, four bytes for each one: blue, green, red and how solid it is.
public class OpenPicture(public val width: Int, public val height: Int, public val pixels: ByteArray)

// Opens and packs pictures, for extensions that put scrambled pages back together.
public interface PictureTool {
    // Null when the picture can not be read.
    public fun open(bytes: ByteArray): OpenPicture?

    // The kind is JPEG, PNG or WEBP, and the quality goes to 100.
    public fun pack(picture: OpenPicture, kind: String, quality: Int): ByteArray

    // How wide a line of text is, how far it goes up from its base line and how far down. Null when this tool draws no text.
    public fun measure(text: String, size: Float, bold: Boolean): FloatArray? = null

    // One line of text in white, with its base line as far down as measure says. A stroke above zero draws only the outline, that wide.
    public fun words(text: String, size: Float, bold: Boolean, stroke: Float): OpenPicture? = null
}

// What the system itself can open, or null where an app has to bring its own.
internal expect fun systemPictures(): PictureTool?
