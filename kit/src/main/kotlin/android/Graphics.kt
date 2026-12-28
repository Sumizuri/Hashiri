@file:Suppress("PackageDirectoryMismatch")

package android.graphics

import com.notakari.hashiri.kit.Host
import java.io.InputStream
import java.io.OutputStream
import java.nio.Buffer
import java.nio.ByteBuffer
import java.nio.IntBuffer

// A picture as plain numbers, one for each pixel.
public class Bitmap internal constructor(private val pixels: IntArray, private val width: Int, private val height: Int) {
    public fun getWidth(): Int = width

    public fun getHeight(): Int = height

    public fun getConfig(): Config = Config.ARGB_8888

    public fun isRecycled(): Boolean = false

    public fun recycle() {}

    public fun getPixel(x: Int, y: Int): Int = pixels[y * width + x]

    public fun setPixel(x: Int, y: Int, color: Int) {
        pixels[y * width + x] = color
    }

    public fun getPixels(out: IntArray, offset: Int, stride: Int, x: Int, y: Int, width: Int, height: Int) {
        for (row in 0 until height) System.arraycopy(pixels, (y + row) * this.width + x, out, offset + row * stride, width)
    }

    public fun setPixels(from: IntArray, offset: Int, stride: Int, x: Int, y: Int, width: Int, height: Int) {
        for (row in 0 until height) System.arraycopy(from, offset + row * stride, pixels, (y + row) * this.width + x, width)
    }

    internal fun take(from: Bitmap, fromX: Int, fromY: Int, x: Int, y: Int, width: Int, height: Int): Unit =
        from.getPixels(pixels, y * this.width + x, this.width, fromX, fromY, width, height)

    public fun eraseColor(color: Int): Unit = pixels.fill(color)

    public fun setPremultiplied(value: Boolean) {}

    public fun setHasAlpha(value: Boolean) {}

    public fun hasAlpha(): Boolean = true

    public fun isMutable(): Boolean = true

    public fun getByteCount(): Int = pixels.size * 4

    public fun getRowBytes(): Int = width * 4

    // The bytes of each pixel stand as red, green, blue and how solid it is.
    public fun copyPixelsFromBuffer(from: Buffer) {
        if (from is IntBuffer) {
            for (at in pixels.indices) pixels[at] = turned(from.get())
            return
        }
        val bytes = from as ByteBuffer
        for (at in pixels.indices) {
            val red = bytes.get().toInt() and 255
            val green = bytes.get().toInt() and 255
            val blue = bytes.get().toInt() and 255
            pixels[at] = (bytes.get().toInt() and 255 shl 24) or (red shl 16) or (green shl 8) or blue
        }
    }

    // Red and blue change places.
    private fun turned(color: Int): Int = (color and 0xff00ff00.toInt()) or (color and 255 shl 16) or (color shr 16 and 255)

    internal fun raw(): IntArray = pixels

    public fun copy(config: Config, mutable: Boolean): Bitmap = Bitmap(pixels.copyOf(), width, height)

    public fun compress(kind: CompressFormat, quality: Int, out: OutputStream): Boolean {
        out.write(Host.packPicture(pixels, width, height, kind.name, quality))
        return true
    }

    public enum class Config { ALPHA_8, RGB_565, ARGB_4444, ARGB_8888, RGBA_F16, HARDWARE }

    public enum class CompressFormat { JPEG, PNG, WEBP, WEBP_LOSSY, WEBP_LOSSLESS }

    public companion object {
        @JvmStatic
        public fun createBitmap(width: Int, height: Int, config: Config): Bitmap = Bitmap(IntArray(width * height), width, height)

        @JvmStatic
        public fun createBitmap(colors: IntArray, width: Int, height: Int, config: Config): Bitmap = Bitmap(colors.copyOf(width * height), width, height)

        @JvmStatic
        public fun createBitmap(from: Bitmap): Bitmap = from

        @JvmStatic
        public fun createScaledBitmap(from: Bitmap, width: Int, height: Int, filter: Boolean): Bitmap {
            val out = createBitmap(width, height, Config.ARGB_8888)
            Canvas(out).drawBitmap(from, null, Rect(0, 0, width, height), null)
            return out
        }

        @JvmStatic
        public fun createBitmap(from: Bitmap, x: Int, y: Int, width: Int, height: Int): Bitmap {
            val out = Bitmap(IntArray(width * height), width, height)
            from.getPixels(out.pixels, 0, width, x, y, width, height)
            return out
        }
    }
}

public object BitmapFactory {
    @JvmStatic
    public fun decodeByteArray(bytes: ByteArray, from: Int, length: Int): Bitmap? = decodeByteArray(bytes, from, length, null)

    @JvmStatic
    public fun decodeByteArray(bytes: ByteArray, from: Int, length: Int, options: Options?): Bitmap? {
        val whole = if (from == 0 && length == bytes.size) bytes else bytes.copyOfRange(from, from + length)
        val all = Host.openPicture(whole) ?: return null
        options?.outWidth = all[0]
        options?.outHeight = all[1]
        return if (options?.inJustDecodeBounds == true) null else Bitmap(all.copyOfRange(2, all.size), all[0], all[1])
    }

    @JvmStatic
    public fun decodeStream(stream: InputStream): Bitmap? = decodeStream(stream, null, null)

    @JvmStatic
    public fun decodeStream(stream: InputStream, room: Rect?, options: Options?): Bitmap? {
        val bytes = stream.readAllBytes()
        return decodeByteArray(bytes, 0, bytes.size, options)
    }

    public open class Options {
        @JvmField
        public var inMutable: Boolean = false

        @JvmField
        public var inJustDecodeBounds: Boolean = false

        @JvmField
        public var inPreferredConfig: Bitmap.Config = Bitmap.Config.ARGB_8888

        @JvmField
        public var inSampleSize: Int = 1

        @JvmField
        public var outWidth: Int = -1

        @JvmField
        public var outHeight: Int = -1
    }
}
