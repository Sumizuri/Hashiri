@file:Suppress("PackageDirectoryMismatch")

package tachiyomi.decoder

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import java.io.InputStream

public class ImageDecoder private constructor(private val picture: Bitmap) {
    public val width: Int get() = picture.getWidth()

    public val height: Int get() = picture.getHeight()

    public fun decode(region: Rect = Rect(0, 0, width, height), sampleSize: Int = 1): Bitmap? =
        Bitmap.createBitmap(picture, region.left, region.top, region.width(), region.height())

    public fun recycle() {}

    public companion object {
        public fun newInstance(stream: InputStream, cropBorders: Boolean = false, displayProfile: ByteArray? = null): ImageDecoder? =
            BitmapFactory.decodeStream(stream)?.let(::ImageDecoder)
    }
}
