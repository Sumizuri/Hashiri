@file:Suppress("PackageDirectoryMismatch")

package ca.mpreg.imagedecoder

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer

public class ImageDecoder private constructor(private var next: Bitmap?) : Closeable {
    public val isHdr: Boolean get() = false

    public fun decodeNext(): Frame? = next?.let(::Frame).also { next = null }

    override fun close() {}

    public class Frame internal constructor(private val picture: Bitmap) : Closeable {
        public val width: Int get() = picture.getWidth()

        public val height: Int get() = picture.getHeight()

        public val image: ByteBuffer by lazy {
            val pixels = picture.raw()
            val out = ByteArray(pixels.size * 4)
            for (at in pixels.indices) {
                val color = pixels[at]
                out[at * 4] = (color shr 16).toByte()
                out[at * 4 + 1] = (color shr 8).toByte()
                out[at * 4 + 2] = color.toByte()
                out[at * 4 + 3] = (color ushr 24).toByte()
            }
            ByteBuffer.wrap(out)
        }

        override fun close() {}
    }

    public companion object {
        public fun open(stream: InputStream, hdr: Boolean = false): ImageDecoder =
            ImageDecoder(BitmapFactory.decodeStream(stream) ?: throw IOException("The picture can not be read"))
    }
}
