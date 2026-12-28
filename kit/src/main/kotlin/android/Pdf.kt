@file:Suppress("PackageDirectoryMismatch")

package android.graphics.pdf

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Rect
import android.os.ParcelFileDescriptor
import java.io.IOException

// Android draws the pages of a PDF itself, and no such part is here.
public open class PdfRenderer(from: ParcelFileDescriptor) : AutoCloseable {
    init {
        throw IOException("Chapters made of a PDF can not be shown here")
    }

    public open fun getPageCount(): Int = 0

    public open fun openPage(at: Int): Page = throw IllegalArgumentException()

    override fun close() {}

    public open class Page : AutoCloseable {
        public open fun getWidth(): Int = 0

        public open fun getHeight(): Int = 0

        public open fun render(into: Bitmap, room: Rect?, matrix: Matrix?, mode: Int) {}

        override fun close() {}
    }
}
