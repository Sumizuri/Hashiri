@file:Suppress("PackageDirectoryMismatch")

package android.text

import android.graphics.Canvas
import android.graphics.Paint

public open class TextPaint : Paint {
    @JvmField
    public var bgColor: Int = 0

    @JvmField
    public var baselineShift: Int = 0

    @JvmField
    public var linkColor: Int = 0

    public constructor() : super()

    public constructor(flags: Int) : super(flags)

    public constructor(from: Paint) : super(from)
}

public abstract class Layout {
    public abstract fun getLineCount(): Int

    public abstract fun getHeight(): Int

    public abstract fun draw(canvas: Canvas)

    public enum class Alignment { ALIGN_NORMAL, ALIGN_OPPOSITE, ALIGN_CENTER }

    public companion object {
        public const val BREAK_STRATEGY_SIMPLE: Int = 0
        public const val HYPHENATION_FREQUENCY_NONE: Int = 0

        // The width of the widest line when nothing is broken.
        @JvmStatic
        public fun getDesiredWidth(text: CharSequence, paint: TextPaint): Float = text.toString().split('\n').maxOf(paint::measureText)
    }
}

// Text broken into lines that fit a width.
public open class StaticLayout(
    text: CharSequence,
    private val paint: TextPaint,
    private val width: Int,
    private val align: Alignment,
    stretch: Float,
    extra: Float,
    room: Boolean,
) : Layout() {
    private val lines = broken(text.toString())
    private val high = (paint.descent() - paint.ascent()) * stretch + extra

    override fun getLineCount(): Int = lines.size

    override fun getHeight(): Int = Math.ceil((high * lines.size).toDouble()).toInt()

    public open fun getWidth(): Int = width

    public open fun getLineWidth(line: Int): Float = paint.measureText(lines[line])

    public open fun getLineTop(line: Int): Int = (high * line).toInt()

    public open fun getLineBottom(line: Int): Int = getLineTop(line + 1)

    override fun draw(canvas: Canvas) {
        lines.forEachIndexed { at, line ->
            val free = width - paint.measureText(line)
            val x = when (align) {
                Alignment.ALIGN_NORMAL -> 0f
                Alignment.ALIGN_OPPOSITE -> free
                Alignment.ALIGN_CENTER -> free / 2
            }
            canvas.drawText(line, x, high * at - paint.ascent(), paint)
        }
    }

    // A line ends at its last space that fits. A word that is wider than the whole line is cut.
    private fun broken(text: String): List<String> = text.split('\n').flatMap { part ->
        val out = ArrayList<String>()
        var line = ""
        var wide = 0f
        for (word in words(part)) {
            val more = paint.measureText(word)
            if (line.isNotEmpty() && wide + paint.measureText(word.trimEnd()) > width) {
                out += line.trimEnd()
                line = ""
                wide = 0f
            }
            if (more > width) {
                for (letter in word) {
                    val one = paint.measureText(letter.toString())
                    if (line.isNotEmpty() && wide + one > width) {
                        out += line
                        line = ""
                        wide = 0f
                    }
                    line += letter
                    wide += one
                }
            } else {
                line += word
                wide += more
            }
        }
        out += line.trimEnd()
        out
    }

    // Words with the spaces after them. Scripts that use no spaces may break after every letter.
    private fun words(text: String): List<String> {
        val out = ArrayList<String>()
        val word = StringBuilder()
        for (letter in text) {
            val alone = letter in '\u3040'..'\u9fff' || letter in '\uac00'..'\ud7a3'
            if (word.isNotEmpty() && (alone || (letter != ' ' && word.last() == ' '))) {
                out += word.toString()
                word.setLength(0)
            }
            word.append(letter)
        }
        if (word.isNotEmpty()) out += word.toString()
        return out
    }

    public open class Builder private constructor(private val text: CharSequence, private val paint: TextPaint, private val width: Int) {
        private var align = Alignment.ALIGN_NORMAL
        private var stretch = 1f
        private var extra = 0f

        public open fun setAlignment(value: Alignment): Builder = apply { align = value }

        public open fun setBreakStrategy(value: Int): Builder = this

        public open fun setHyphenationFrequency(value: Int): Builder = this

        public open fun setIncludePad(value: Boolean): Builder = this

        public open fun setMaxLines(value: Int): Builder = this

        public open fun setLineSpacing(extra: Float, stretch: Float): Builder = apply {
            this.extra = extra
            this.stretch = stretch
        }

        public open fun build(): StaticLayout = StaticLayout(text, paint, width, align, stretch, extra, true)

        public companion object {
            @JvmStatic
            public fun obtain(text: CharSequence, from: Int, to: Int, paint: TextPaint, width: Int): Builder =
                Builder(text.subSequence(from, to), paint, width)
        }
    }
}
