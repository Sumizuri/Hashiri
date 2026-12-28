@file:Suppress("PackageDirectoryMismatch")

package eu.kanade.tachiyomi.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.InputStream

public object ImageDecoder {
    public fun decode(stream: InputStream): Bitmap? = BitmapFactory.decodeStream(stream)
}
