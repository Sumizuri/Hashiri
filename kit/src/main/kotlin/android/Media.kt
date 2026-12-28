@file:Suppress("PackageDirectoryMismatch")

package android.media

import android.graphics.Bitmap
import android.os.Handler
import android.view.Surface
import java.io.Closeable
import java.nio.ByteBuffer

public abstract class MediaDataSource : Closeable {
    public abstract fun readAt(at: Long, into: ByteArray, from: Int, size: Int): Int

    public abstract fun getSize(): Long
}

// Nothing here can open a film to take its pictures.
public open class MediaMetadataRetriever {
    public open fun setDataSource(from: MediaDataSource): Unit = throw UnsupportedOperationException("Pictures can not be taken from a film here")

    public open fun extractMetadata(key: Int): String? = null

    public open fun getFramesAtIndex(at: Int, count: Int): List<Bitmap> = emptyList()

    public open fun release() {}
}

public abstract class Image {
    public abstract fun getWidth(): Int

    public abstract fun getHeight(): Int

    public abstract fun getPlanes(): Array<Plane>

    public abstract fun close()

    public abstract class Plane {
        public abstract fun getBuffer(): ByteBuffer

        public abstract fun getPixelStride(): Int

        public abstract fun getRowStride(): Int
    }
}

public open class ImageReader private constructor() {
    public open fun acquireLatestImage(): Image? = null

    public open fun getSurface(): Surface = Surface()

    public open fun setOnImageAvailableListener(listener: OnImageAvailableListener?, handler: Handler?) {}

    public open fun close() {}

    public fun interface OnImageAvailableListener {
        public fun onImageAvailable(reader: ImageReader)
    }

    public companion object {
        @JvmStatic
        public fun newInstance(width: Int, height: Int, format: Int, count: Int): ImageReader = ImageReader()
    }
}
