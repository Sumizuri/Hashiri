@file:Suppress("PackageDirectoryMismatch")

package android.graphics

public open class Point(@JvmField public var x: Int, @JvmField public var y: Int) {
    public constructor() : this(0, 0)
}

public open class PointF(@JvmField public var x: Float, @JvmField public var y: Float) {
    public constructor() : this(0f, 0f)
}

public class Rect(@JvmField public var left: Int, @JvmField public var top: Int, @JvmField public var right: Int, @JvmField public var bottom: Int) {
    public constructor() : this(0, 0, 0, 0)

    public constructor(from: Rect) : this(from.left, from.top, from.right, from.bottom)

    public fun width(): Int = right - left

    public fun height(): Int = bottom - top

    public fun isEmpty(): Boolean = left >= right || top >= bottom

    public fun centerX(): Int = (left + right) shr 1

    public fun centerY(): Int = (top + bottom) shr 1

    public fun exactCenterX(): Float = (left + right) * 0.5f

    public fun exactCenterY(): Float = (top + bottom) * 0.5f

    public fun contains(x: Int, y: Int): Boolean = !isEmpty() && x >= left && x < right && y >= top && y < bottom

    public fun inset(x: Int, y: Int): Unit = set(left + x, top + y, right - x, bottom - y)

    public fun offset(x: Int, y: Int): Unit = set(left + x, top + y, right + x, bottom + y)

    public fun set(left: Int, top: Int, right: Int, bottom: Int) {
        this.left = left
        this.top = top
        this.right = right
        this.bottom = bottom
    }

    override fun equals(other: Any?): Boolean = other is Rect && other.left == left && other.top == top && other.right == right && other.bottom == bottom

    override fun hashCode(): Int = 31 * (31 * (31 * left + top) + right) + bottom

    override fun toString(): String = "Rect($left, $top - $right, $bottom)"
}

public class RectF(@JvmField public var left: Float, @JvmField public var top: Float, @JvmField public var right: Float, @JvmField public var bottom: Float) {
    public constructor() : this(0f, 0f, 0f, 0f)

    public constructor(from: Rect) : this(from.left.toFloat(), from.top.toFloat(), from.right.toFloat(), from.bottom.toFloat())

    public fun width(): Float = right - left

    public fun height(): Float = bottom - top

    public fun centerX(): Float = (left + right) * 0.5f

    public fun centerY(): Float = (top + bottom) * 0.5f

    public fun isEmpty(): Boolean = left >= right || top >= bottom

    public fun inset(x: Float, y: Float): Unit = set(left + x, top + y, right - x, bottom - y)

    public fun set(left: Float, top: Float, right: Float, bottom: Float) {
        this.left = left
        this.top = top
        this.right = right
        this.bottom = bottom
    }

    override fun toString(): String = "RectF($left, $top, $right, $bottom)"
}

// Lines and curves, kept as many short straight pieces.
public open class Path {
    internal val runs = ArrayList<ArrayList<Float>>()

    public open fun moveTo(x: Float, y: Float) {
        runs += arrayListOf(x, y)
    }

    public open fun lineTo(x: Float, y: Float) {
        if (runs.isEmpty()) moveTo(0f, 0f)
        runs.last() += listOf(x, y)
    }

    public open fun quadTo(x1: Float, y1: Float, x2: Float, y2: Float) {
        if (runs.isEmpty()) moveTo(0f, 0f)
        val run = runs.last()
        val x = run[run.size - 2]
        val y = run[run.size - 1]
        for (step in 1..Steps) {
            val t = step / Steps.toFloat()
            val s = 1 - t
            lineTo(s * s * x + 2 * s * t * x1 + t * t * x2, s * s * y + 2 * s * t * y1 + t * t * y2)
        }
    }

    public open fun close() {
        val run = runs.lastOrNull() ?: return
        run += listOf(run[0], run[1])
    }

    public open fun reset(): Unit = runs.clear()

    private companion object {
        const val Steps = 12
    }
}

// How a point moves: x and y are stretched, turned and shifted by six numbers.
public open class Matrix {
    internal var n: FloatArray = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f)

    public constructor()

    public constructor(from: Matrix?) {
        if (from != null) n = from.n.copyOf()
    }

    public open fun reset() {
        n = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f)
    }

    public open fun postScale(x: Float, y: Float): Boolean = after(floatArrayOf(x, 0f, 0f, 0f, y, 0f))

    public open fun postScale(x: Float, y: Float, atX: Float, atY: Float): Boolean = after(floatArrayOf(x, 0f, atX - x * atX, 0f, y, atY - y * atY))

    public open fun postTranslate(x: Float, y: Float): Boolean = after(floatArrayOf(1f, 0f, x, 0f, 1f, y))

    public open fun postRotate(degrees: Float): Boolean = after(turn(degrees, 0f, 0f))

    public open fun postRotate(degrees: Float, atX: Float, atY: Float): Boolean = after(turn(degrees, atX, atY))

    public open fun setScale(x: Float, y: Float) {
        reset()
        postScale(x, y)
    }

    public open fun setTranslate(x: Float, y: Float) {
        reset()
        postTranslate(x, y)
    }

    public open fun setRotate(degrees: Float) {
        reset()
        postRotate(degrees)
    }

    private fun after(m: FloatArray): Boolean {
        n = joined(m, n)
        return true
    }

    internal fun before(m: FloatArray) {
        n = joined(n, m)
    }

    internal companion object {
        // First b, then a.
        fun joined(a: FloatArray, b: FloatArray): FloatArray = floatArrayOf(
            a[0] * b[0] + a[1] * b[3], a[0] * b[1] + a[1] * b[4], a[0] * b[2] + a[1] * b[5] + a[2],
            a[3] * b[0] + a[4] * b[3], a[3] * b[1] + a[4] * b[4], a[3] * b[2] + a[4] * b[5] + a[5],
        )

        fun turn(degrees: Float, x: Float, y: Float): FloatArray {
            val angle = Math.toRadians(degrees.toDouble())
            val c = Math.cos(angle).toFloat()
            val s = Math.sin(angle).toFloat()
            return floatArrayOf(c, -s, x - c * x + s * y, s, c, y - s * x - c * y)
        }

        fun back(m: FloatArray): FloatArray? {
            val size = m[0] * m[4] - m[1] * m[3]
            if (size == 0f) return null
            return floatArrayOf(
                m[4] / size, -m[1] / size, (m[1] * m[5] - m[2] * m[4]) / size,
                -m[3] / size, m[0] / size, (m[2] * m[3] - m[0] * m[5]) / size,
            )
        }
    }
}
