package com.notakari.hashiri.jar

import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo

internal object SkiaPictures : PictureTool {
    private fun shape(width: Int, height: Int) = ImageInfo(width, height, ColorType.BGRA_8888, ColorAlphaType.UNPREMUL)

    override fun measure(text: String, size: Float, bold: Boolean) = JavaWords.measure(text, size, bold)

    override fun words(text: String, size: Float, bold: Boolean, stroke: Float) = JavaWords.words(text, size, bold, stroke)

    override fun open(bytes: ByteArray): OpenPicture? {
        val image = runCatching { Image.makeFromEncoded(bytes) }.getOrNull() ?: return null
        return image.use {
            Bitmap().use { bitmap ->
                bitmap.allocPixels(shape(image.width, image.height))
                if (!image.readPixels(bitmap)) return null
                bitmap.readPixels()?.let { OpenPicture(image.width, image.height, it) }
            }
        }
    }

    override fun pack(picture: OpenPicture, kind: String, quality: Int): ByteArray {
        val format = when (kind) {
            "PNG" -> EncodedImageFormat.PNG
            "WEBP" -> EncodedImageFormat.WEBP
            else -> EncodedImageFormat.JPEG
        }
        val info = shape(picture.width, picture.height)
        return Image.makeRaster(info, picture.pixels, info.minRowBytes).use { image ->
            checkNotNull(image.encodeToData(format, quality)) { "the picture could not be packed" }.use { it.bytes }
        }
    }
}
