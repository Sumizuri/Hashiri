package com.notakari.hashiri.jar

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.ceil

internal actual fun systemPictures(): PictureTool? = object : PictureTool {
    override fun open(bytes: ByteArray): OpenPicture? {
        return taken(BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null)
    }

    private fun pen(size: Float, bold: Boolean) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = size
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    override fun measure(text: String, size: Float, bold: Boolean): FloatArray {
        val pen = pen(size, bold)
        return floatArrayOf(pen.measureText(text), -pen.ascent(), pen.descent())
    }

    override fun words(text: String, size: Float, bold: Boolean, stroke: Float): OpenPicture {
        val (wide, up, down) = measure(text, size, bold)
        val pen = pen(size, bold)
        if (stroke > 0) {
            pen.style = Paint.Style.FILL_AND_STROKE
            pen.strokeWidth = stroke
            pen.strokeJoin = Paint.Join.ROUND
        }
        val bitmap = Bitmap.createBitmap(ceil(wide + stroke).toInt() + 1, ceil(up + down + stroke).toInt() + 1, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawText(text, stroke / 2, up + stroke / 2, pen)
        return taken(bitmap)
    }

    private fun taken(bitmap: Bitmap): OpenPicture {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val out = ByteBuffer.allocate(pixels.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        out.asIntBuffer().put(pixels)
        return OpenPicture(bitmap.width, bitmap.height, out.array()).also { bitmap.recycle() }
    }

    override fun pack(picture: OpenPicture, kind: String, quality: Int): ByteArray {
        val pixels = IntArray(picture.width * picture.height)
        ByteBuffer.wrap(picture.pixels).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().get(pixels)
        val bitmap = Bitmap.createBitmap(pixels, picture.width, picture.height, Bitmap.Config.ARGB_8888)
        val out = ByteArrayOutputStream()
        bitmap.compress(format(kind), quality, out)
        bitmap.recycle()
        return out.toByteArray()
    }

    @Suppress("DEPRECATION")
    private fun format(kind: String): Bitmap.CompressFormat = when {
        kind == "PNG" -> Bitmap.CompressFormat.PNG
        kind != "WEBP" -> Bitmap.CompressFormat.JPEG
        Build.VERSION.SDK_INT >= 30 -> Bitmap.CompressFormat.WEBP_LOSSY
        else -> Bitmap.CompressFormat.WEBP
    }
}
