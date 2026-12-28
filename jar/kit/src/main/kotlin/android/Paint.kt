@file:Suppress("PackageDirectoryMismatch")

package android.graphics

import com.notakari.hashiri.kit.Host
import java.io.File

public open class Color {
    public companion object {
        public const val BLACK: Int = -16777216
        public const val WHITE: Int = -1
        public const val TRANSPARENT: Int = 0

        private val Names = mapOf(
            "black" to BLACK, "white" to WHITE, "red" to 0xffff0000.toInt(), "green" to 0xff00ff00.toInt(), "blue" to 0xff0000ff.toInt(),
            "gray" to 0xff888888.toInt(), "grey" to 0xff888888.toInt(), "darkgray" to 0xff444444.toInt(), "lightgray" to 0xffcccccc.toInt(),
            "yellow" to 0xffffff00.toInt(), "cyan" to 0xff00ffff.toInt(), "magenta" to 0xffff00ff.toInt(),
        )

        @JvmStatic
        public fun rgb(red: Int, green: Int, blue: Int): Int = argb(255, red, green, blue)

        @JvmStatic
        public fun argb(alpha: Int, red: Int, green: Int, blue: Int): Int = (alpha shl 24) or (red shl 16) or (green shl 8) or blue

        @JvmStatic
        public fun alpha(color: Int): Int = color ushr 24

        @JvmStatic
        public fun red(color: Int): Int = color shr 16 and 255

        @JvmStatic
        public fun green(color: Int): Int = color shr 8 and 255

        @JvmStatic
        public fun blue(color: Int): Int = color and 255

        @JvmStatic
        public fun parseColor(text: String): Int {
            if (!text.startsWith("#")) return Names[text.lowercase()] ?: throw IllegalArgumentException("Unknown color")
            val number = text.drop(1).toLong(16)
            return when (text.length) {
                7 -> (number or 0xff000000).toInt()
                9 -> number.toInt()
                else -> throw IllegalArgumentException("Unknown color")
            }
        }
    }
}

public open class ColorFilter

public open class ColorMatrix(private val numbers: FloatArray) {
    public constructor() : this(floatArrayOf(1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f))

    public fun getArray(): FloatArray = numbers
}

public open class ColorMatrixColorFilter(private val numbers: FloatArray) : ColorFilter() {
    public constructor(matrix: ColorMatrix) : this(matrix.getArray())

    internal fun changed(color: Int): Int {
        val parts = floatArrayOf((color shr 16 and 255).toFloat(), (color shr 8 and 255).toFloat(), (color and 255).toFloat(), (color ushr 24).toFloat())
        fun row(at: Int): Int {
            var sum = numbers[at + 4]
            for (i in 0..3) sum += numbers[at + i] * parts[i]
            return sum.toInt().coerceIn(0, 255)
        }
        return Color.argb(row(15), row(0), row(5), row(10))
    }
}

// There is one plain letter form here, thin or bold. A font file an extension brings is not read.
public open class Typeface private constructor(internal val bold: Boolean) {
    public open fun isBold(): Boolean = bold

    public companion object {
        public const val NORMAL: Int = 0
        public const val BOLD: Int = 1

        @JvmField
        public val DEFAULT: Typeface = Typeface(false)

        @JvmField
        public val DEFAULT_BOLD: Typeface = Typeface(true)

        @JvmField
        public val SANS_SERIF: Typeface = DEFAULT

        @JvmField
        public val SERIF: Typeface = DEFAULT

        @JvmField
        public val MONOSPACE: Typeface = DEFAULT

        @JvmStatic
        public fun create(from: Typeface?, style: Int): Typeface = if (style and BOLD != 0) DEFAULT_BOLD else DEFAULT

        @JvmStatic
        public fun create(name: String?, style: Int): Typeface = if (style and BOLD != 0) DEFAULT_BOLD else DEFAULT

        @JvmStatic
        public fun createFromFile(file: File): Typeface = DEFAULT

        @JvmStatic
        public fun createFromFile(path: String): Typeface = DEFAULT
    }
}

public open class Paint(private var flags: Int) {
    private var color = Color.BLACK
    private var style = Style.FILL
    private var stroke = 0f
    private var size = 12f
    private var stretch = 1f
    private var spacing = 0f
    private var align = Align.LEFT
    private var face: Typeface? = null
    private var filter: ColorFilter? = null

    public constructor() : this(0)

    public constructor(from: Paint) : this(from.flags) {
        set(from)
    }

    public open fun set(from: Paint) {
        color = from.color
        style = from.style
        stroke = from.stroke
        size = from.size
        stretch = from.stretch
        spacing = from.spacing
        align = from.align
        face = from.face
        filter = from.filter
    }

    public open fun getColor(): Int = color

    public open fun setColor(value: Int) {
        color = value
    }

    public open fun getAlpha(): Int = color ushr 24

    public open fun setAlpha(value: Int) {
        color = (color and 0xffffff) or (value shl 24)
    }

    public open fun getStyle(): Style = style

    public open fun setStyle(value: Style) {
        style = value
    }

    public open fun getStrokeWidth(): Float = stroke

    public open fun setStrokeWidth(value: Float) {
        stroke = value
    }

    public open fun getTextSize(): Float = size

    public open fun setTextSize(value: Float) {
        size = value
    }

    public open fun getTextScaleX(): Float = stretch

    public open fun setTextScaleX(value: Float) {
        stretch = value
    }

    public open fun getLetterSpacing(): Float = spacing

    public open fun setLetterSpacing(value: Float) {
        spacing = value
    }

    public open fun getTextAlign(): Align = align

    public open fun setTextAlign(value: Align) {
        align = value
    }

    public open fun getTypeface(): Typeface? = face

    public open fun setTypeface(value: Typeface?): Typeface? {
        face = value
        return value
    }

    public open fun getColorFilter(): ColorFilter? = filter

    public open fun setColorFilter(value: ColorFilter?): ColorFilter? {
        filter = value
        return value
    }

    public open fun setAntiAlias(value: Boolean) {}

    public open fun setFilterBitmap(value: Boolean) {}

    public open fun setDither(value: Boolean) {}

    public open fun setSubpixelText(value: Boolean) {}

    public open fun setFakeBoldText(value: Boolean) {}

    public open fun setUnderlineText(value: Boolean) {}

    public open fun setStrokeCap(value: Cap) {}

    public open fun setStrokeJoin(value: Join) {}

    public open fun setStrokeMiter(value: Float) {}

    public open fun setShadowLayer(size: Float, x: Float, y: Float, color: Int) {}

    // The app may be missing a letter, but no other font would be here to draw it.
    public open fun hasGlyph(text: String): Boolean = true

    internal val bold: Boolean get() = face?.bold == true

    private fun sizes(text: String): FloatArray {
        val known = Measured.getOrPut("$size $bold") { HashMap() }
        return known.getOrPut(text) { Host.measure(text, size, bold) ?: floatArrayOf(text.length * size * 0.5f, size * 0.93f, size * 0.24f) }
    }

    public open fun measureText(text: String): Float = if (text.isEmpty()) 0f else (sizes(text)[0] + spacing * size * text.length) * stretch

    public open fun measureText(text: CharSequence, from: Int, to: Int): Float = measureText(text.subSequence(from, to).toString())

    public open fun getTextBounds(text: String, from: Int, to: Int, into: Rect) {
        val part = sizes(text.substring(from, to))
        into.set(0, -part[1].toInt(), part[0].toInt(), part[2].toInt())
    }

    public open fun ascent(): Float = -sizes("X")[1]

    public open fun descent(): Float = sizes("X")[2]

    public open fun getFontSpacing(): Float = descent() - ascent()

    public open fun getFontMetrics(): FontMetrics = FontMetrics().also {
        it.ascent = ascent()
        it.descent = descent()
        it.top = it.ascent * 1.1f
        it.bottom = it.descent * 1.1f
    }

    public open class FontMetrics {
        @JvmField public var top: Float = 0f

        @JvmField public var ascent: Float = 0f

        @JvmField public var descent: Float = 0f

        @JvmField public var bottom: Float = 0f

        @JvmField public var leading: Float = 0f
    }

    public enum class Style { FILL, STROKE, FILL_AND_STROKE }

    public enum class Cap { BUTT, ROUND, SQUARE }

    public enum class Join { MITER, ROUND, BEVEL }

    public enum class Align { LEFT, CENTER, RIGHT }

    public companion object {
        public const val ANTI_ALIAS_FLAG: Int = 1
        public const val FILTER_BITMAP_FLAG: Int = 2

        private val Measured = HashMap<String, HashMap<String, FloatArray>>()
    }
}
