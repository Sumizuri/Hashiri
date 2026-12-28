package com.notakari.hashiri.jar

import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.font.FontRenderContext
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam
import kotlin.math.ceil

// Skia reads every kind, and an app made with Compose already has it. Java itself reads no WebP.
internal actual fun systemPictures(): PictureTool? {
    val hasSkia = runCatching { Class.forName("org.jetbrains.skia.Image", false, PictureTool::class.java.classLoader) }.isSuccess
    return if (hasSkia) SkiaPictures else JavaPictures
}

// Text drawn by Java itself, which every desktop has, with the plain font of the system.
internal object JavaWords {
    private val room = FontRenderContext(null, true, true)

    private fun font(size: Float, bold: Boolean) = Font(Font.SANS_SERIF, if (bold) Font.BOLD else Font.PLAIN, 1).deriveFont(size)

    fun measure(text: String, size: Float, bold: Boolean): FloatArray {
        val font = font(size, bold)
        val high = font.getLineMetrics(text, room)
        return floatArrayOf(font.getStringBounds(text, room).width.toFloat(), high.ascent, high.descent)
    }

    fun words(text: String, size: Float, bold: Boolean, stroke: Float): OpenPicture {
        val (wide, up, down) = measure(text, size, bold)
        val image = BufferedImage(ceil(wide + stroke).toInt() + 1, ceil(up + down + stroke).toInt() + 1, BufferedImage.TYPE_INT_ARGB)
        val pen = image.createGraphics()
        pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        pen.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON)
        pen.color = Color.WHITE
        val shape = font(size, bold).createGlyphVector(room, text).getOutline(stroke / 2, up + stroke / 2)
        pen.fill(shape)
        if (stroke > 0) {
            pen.stroke = BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
            pen.draw(shape)
        }
        pen.dispose()
        return JavaPictures.taken(image)
    }
}

private object JavaPictures : PictureTool {
    override fun measure(text: String, size: Float, bold: Boolean) = JavaWords.measure(text, size, bold)

    override fun words(text: String, size: Float, bold: Boolean, stroke: Float) = JavaWords.words(text, size, bold, stroke)

    fun taken(image: BufferedImage): OpenPicture {
        val pixels = image.getRGB(0, 0, image.width, image.height, null, 0, image.width)
        val out = ByteBuffer.allocate(pixels.size * 4).order(ByteOrder.LITTLE_ENDIAN)
        out.asIntBuffer().put(pixels)
        return OpenPicture(image.width, image.height, out.array())
    }

    override fun open(bytes: ByteArray): OpenPicture? {
        val image = runCatching { ImageIO.read(ByteArrayInputStream(bytes)) }.getOrNull() ?: return null
        return taken(image)
    }

    override fun pack(picture: OpenPicture, kind: String, quality: Int): ByteArray {
        val solid = kind == "JPEG"
        val image = BufferedImage(picture.width, picture.height, if (solid) BufferedImage.TYPE_INT_RGB else BufferedImage.TYPE_INT_ARGB)
        val pixels = IntArray(picture.width * picture.height)
        ByteBuffer.wrap(picture.pixels).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().get(pixels)
        image.setRGB(0, 0, picture.width, picture.height, pixels, 0, picture.width)
        val out = ByteArrayOutputStream()
        val writer = ImageIO.getImageWritersByFormatName(if (solid) "jpeg" else "png").next()
        ImageIO.createImageOutputStream(out).use { stream ->
            writer.output = stream
            val how = writer.defaultWriteParam
            if (solid) {
                how.compressionMode = ImageWriteParam.MODE_EXPLICIT
                how.compressionQuality = quality / 100f
            }
            writer.write(null, IIOImage(image, null, null), how)
        }
        writer.dispose()
        return out.toByteArray()
    }
}
