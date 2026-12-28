@file:Suppress("PackageDirectoryMismatch")

package android.graphics

import com.notakari.hashiri.kit.Host

// Puts pictures, shapes and lines of text onto a picture.
public open class Canvas(private val into: Bitmap) {
    private var move = Matrix()
    private var clip = Rect(0, 0, into.getWidth(), into.getHeight())
    private val before = ArrayList<Pair<Matrix, Rect>>()

    public open fun getWidth(): Int = into.getWidth()

    public open fun getHeight(): Int = into.getHeight()

    public open fun save(): Int {
        before += Matrix(move) to Rect(clip)
        return before.size
    }

    public open fun restore() {
        val (oldMove, oldClip) = before.removeAt(before.size - 1)
        move = oldMove
        clip = oldClip
    }

    public open fun getSaveCount(): Int = before.size + 1

    public open fun restoreToCount(count: Int) {
        while (before.size >= count && before.isNotEmpty()) restore()
    }

    public open fun translate(x: Float, y: Float): Unit = move.before(floatArrayOf(1f, 0f, x, 0f, 1f, y))

    public open fun scale(x: Float, y: Float): Unit = move.before(floatArrayOf(x, 0f, 0f, 0f, y, 0f))

    public open fun scale(x: Float, y: Float, atX: Float, atY: Float): Unit = move.before(floatArrayOf(x, 0f, atX - x * atX, 0f, y, atY - y * atY))

    public open fun rotate(degrees: Float): Unit = move.before(Matrix.turn(degrees, 0f, 0f))

    public open fun rotate(degrees: Float, x: Float, y: Float): Unit = move.before(Matrix.turn(degrees, x, y))

    public open fun concat(matrix: Matrix?) {
        if (matrix != null) move.before(matrix.n)
    }

    public open fun clipRect(left: Float, top: Float, right: Float, bottom: Float): Boolean {
        val room = covered(left, top, right, bottom)
        clip = Rect(maxOf(clip.left, room.left), maxOf(clip.top, room.top), minOf(clip.right, room.right), minOf(clip.bottom, room.bottom))
        return !clip.isEmpty()
    }

    public open fun clipRect(room: Rect): Boolean = clipRect(room.left.toFloat(), room.top.toFloat(), room.right.toFloat(), room.bottom.toFloat())

    public open fun drawColor(color: Int) {
        if (color ushr 24 == 255 && clip.width() == getWidth() && clip.height() == getHeight()) return into.eraseColor(color)
        for (y in clip.top until clip.bottom) for (x in clip.left until clip.right) put(x, y, color)
    }

    public open fun drawBitmap(from: Bitmap, left: Float, top: Float, paint: Paint?): Unit =
        picture(from, Rect(0, 0, from.getWidth(), from.getHeight()), left, top, left + from.getWidth(), top + from.getHeight(), paint)

    public open fun drawBitmap(from: Bitmap, source: Rect?, target: Rect, paint: Paint?): Unit =
        picture(from, source, target.left.toFloat(), target.top.toFloat(), target.right.toFloat(), target.bottom.toFloat(), paint)

    public open fun drawBitmap(from: Bitmap, source: Rect?, target: RectF, paint: Paint?): Unit =
        picture(from, source, target.left, target.top, target.right, target.bottom, paint)

    public open fun drawBitmap(from: Bitmap, matrix: Matrix, paint: Paint?) {
        save()
        concat(matrix)
        drawBitmap(from, 0f, 0f, paint)
        restore()
    }

    private fun picture(from: Bitmap, source: Rect?, left: Float, top: Float, right: Float, bottom: Float, paint: Paint?) {
        val part = source ?: Rect(0, 0, from.getWidth(), from.getHeight())
        val n = move.n
        val filter = paint?.getColorFilter() as? ColorMatrixColorFilter
        val x = left + n[2]
        val y = top + n[5]
        val straight = n[0] == 1f && n[4] == 1f && n[1] == 0f && n[3] == 0f && x == x.toInt().toFloat() && y == y.toInt().toFloat()
        if (straight && filter == null && (paint == null || paint.getAlpha() == 255) && right - left == part.width().toFloat() && bottom - top == part.height().toFloat()) {
            return copyRows(from, part, x.toInt(), y.toInt())
        }
        val stretchX = part.width() / (right - left)
        val stretchY = part.height() / (bottom - top)
        val alpha = paint?.getAlpha() ?: 255
        val pixels = from.raw()
        val wide = from.getWidth()
        fill(left, top, right, bottom) { atX, atY ->
            val fromX = part.left + ((atX - left) * stretchX).toInt()
            val fromY = part.top + ((atY - top) * stretchY).toInt()
            if (fromX < 0 || fromX >= wide || fromY < 0 || fromY >= from.getHeight()) return@fill 0
            val color = pixels[fromY * wide + fromX].let { filter?.changed(it) ?: it }
            if (alpha == 255) color else (color and 0xffffff) or ((color ushr 24) * alpha / 255 shl 24)
        }
    }

    // A piece that keeps its size moves a whole row at a time.
    private fun copyRows(from: Bitmap, part: Rect, toX: Int, toY: Int) {
        val moveX = part.left - toX
        val moveY = part.top - toY
        val left = maxOf(clip.left, toX, -moveX)
        val right = minOf(clip.right, toX + part.width(), from.getWidth() - moveX)
        val top = maxOf(clip.top, toY, -moveY)
        val bottom = minOf(clip.bottom, toY + part.height(), from.getHeight() - moveY)
        if (left < right && top < bottom) into.take(from, left + moveX, top + moveY, left, top, right - left, bottom - top)
    }

    public open fun drawRect(left: Float, top: Float, right: Float, bottom: Float, paint: Paint): Unit = round(left, top, right, bottom, 0f, paint)

    public open fun drawRect(room: RectF, paint: Paint): Unit = drawRect(room.left, room.top, room.right, room.bottom, paint)

    public open fun drawRect(room: Rect, paint: Paint): Unit = drawRect(RectF(room), paint)

    public open fun drawRoundRect(room: RectF, x: Float, y: Float, paint: Paint): Unit = round(room.left, room.top, room.right, room.bottom, minOf(x, y), paint)

    public open fun drawRoundRect(left: Float, top: Float, right: Float, bottom: Float, x: Float, y: Float, paint: Paint): Unit =
        round(left, top, right, bottom, minOf(x, y), paint)

    public open fun drawCircle(x: Float, y: Float, size: Float, paint: Paint): Unit = round(x - size, y - size, x + size, y + size, size, paint)

    // How far a point lies outside the shape decides whether it is filled, on the outline or left alone.
    private fun round(left: Float, top: Float, right: Float, bottom: Float, corner: Float, paint: Paint) {
        val half = if (paint.getStyle() == Paint.Style.FILL) 0f else maxOf(1f, paint.getStrokeWidth()) / 2
        val color = paint.getColor()
        val middleX = (left + right) / 2
        val middleY = (top + bottom) / 2
        fill(left - half, top - half, right + half, bottom + half) { x, y ->
            val awayX = Math.abs(x - middleX) - (right - left) / 2 + corner
            val awayY = Math.abs(y - middleY) - (bottom - top) / 2 + corner
            val outX = maxOf(awayX, 0f)
            val outY = maxOf(awayY, 0f)
            val far = Math.sqrt((outX * outX + outY * outY).toDouble()).toFloat() + minOf(maxOf(awayX, awayY), 0f) - corner
            val on = if (paint.getStyle() == Paint.Style.STROKE) far <= half && far >= -half else far <= half
            if (on) color else 0
        }
    }

    public open fun drawLine(x1: Float, y1: Float, x2: Float, y2: Float, paint: Paint): Unit = stroke(listOf(x1, y1, x2, y2), paint)

    public open fun drawPath(path: Path, paint: Paint) {
        if (paint.getStyle() != Paint.Style.STROKE) inside(path, paint.getColor())
        if (paint.getStyle() != Paint.Style.FILL) path.runs.forEach { stroke(it, paint) }
    }

    private fun inside(path: Path, color: Int) {
        val all = path.runs.flatten()
        if (all.isEmpty()) return
        val across = all.filterIndexed { at, _ -> at % 2 == 0 }
        val down = all.filterIndexed { at, _ -> at % 2 == 1 }
        fill(across.min(), down.min(), across.max(), down.max()) { x, y ->
            var turns = 0
            for (run in path.runs) {
                val count = run.size / 2
                for (at in 0 until count) {
                    val next = (at + 1) % count
                    val y1 = run[at * 2 + 1]
                    val y2 = run[next * 2 + 1]
                    if (y1 <= y == y2 <= y) continue
                    val crossing = run[at * 2] + (y - y1) * (run[next * 2] - run[at * 2]) / (y2 - y1)
                    if (crossing > x) turns += if (y2 > y1) 1 else -1
                }
            }
            if (turns != 0) color else 0
        }
    }

    private fun stroke(points: List<Float>, paint: Paint) {
        val half = maxOf(1f, paint.getStrokeWidth()) / 2
        for (at in 0 until points.size / 2 - 1) {
            val x1 = points[at * 2]
            val y1 = points[at * 2 + 1]
            val runX = points[at * 2 + 2] - x1
            val runY = points[at * 2 + 3] - y1
            val long = runX * runX + runY * runY
            fill(minOf(x1, x1 + runX) - half, minOf(y1, y1 + runY) - half, maxOf(x1, x1 + runX) + half, maxOf(y1, y1 + runY) + half) { x, y ->
                val along = if (long == 0f) 0f else (((x - x1) * runX + (y - y1) * runY) / long).coerceIn(0f, 1f)
                val offX = x - x1 - along * runX
                val offY = y - y1 - along * runY
                if (offX * offX + offY * offY <= half * half) paint.getColor() else 0
            }
        }
    }

    public open fun drawText(text: String, x: Float, y: Float, paint: Paint) {
        if (text.isBlank()) return
        val outline = if (paint.getStyle() == Paint.Style.FILL) 0f else maxOf(1f, paint.getStrokeWidth())
        val all = Host.words(text, paint.getTextSize(), paint.bold, outline) ?: return
        val wide = all[0]
        val left = x - when (paint.getTextAlign()) {
            Paint.Align.LEFT -> 0f
            Paint.Align.CENTER -> paint.measureText(text) / 2
            Paint.Align.RIGHT -> paint.measureText(text)
        }
        val edge = outline / 2
        val top = y + paint.ascent() - edge
        val stretch = paint.getTextScaleX()
        val color = paint.getColor() and 0xffffff
        val alpha = paint.getAlpha()
        fill(left - edge, top, left - edge + wide * stretch, top + all[1]) { atX, atY ->
            val fromX = ((atX - left + edge) / stretch).toInt()
            val fromY = (atY - top).toInt()
            if (fromX < 0 || fromX >= wide || fromY < 0 || fromY >= all[1]) return@fill 0
            val solid = all[2 + fromY * wide + fromX] ushr 24
            if (solid == 0) 0 else (solid * alpha / 255 shl 24) or color
        }
    }

    public open fun drawText(text: CharSequence, from: Int, to: Int, x: Float, y: Float, paint: Paint): Unit =
        drawText(text.subSequence(from, to).toString(), x, y, paint)

    private fun covered(left: Float, top: Float, right: Float, bottom: Float): Rect {
        val n = move.n
        val x = floatArrayOf(n[0] * left + n[1] * top, n[0] * right + n[1] * top, n[0] * left + n[1] * bottom, n[0] * right + n[1] * bottom)
        val y = floatArrayOf(n[3] * left + n[4] * top, n[3] * right + n[4] * top, n[3] * left + n[4] * bottom, n[3] * right + n[4] * bottom)
        return Rect(
            Math.floor((x.min() + n[2]).toDouble()).toInt(),
            Math.floor((y.min() + n[5]).toDouble()).toInt(),
            Math.ceil((x.max() + n[2]).toDouble()).toInt(),
            Math.ceil((y.max() + n[5]).toDouble()).toInt(),
        )
    }

    // Goes over every pixel a shape may touch and asks for its color, in the measure the shape was given in.
    private inline fun fill(left: Float, top: Float, right: Float, bottom: Float, color: (Float, Float) -> Int) {
        val back = Matrix.back(move.n) ?: return
        val room = covered(left, top, right, bottom)
        for (y in maxOf(clip.top, room.top) until minOf(clip.bottom, room.bottom)) {
            for (x in maxOf(clip.left, room.left) until minOf(clip.right, room.right)) {
                val atX = back[0] * (x + 0.5f) + back[1] * (y + 0.5f) + back[2]
                val atY = back[3] * (x + 0.5f) + back[4] * (y + 0.5f) + back[5]
                if (atX < left || atX >= right || atY < top || atY >= bottom) continue
                val made = color(atX, atY)
                if (made ushr 24 != 0) put(x, y, made)
            }
        }
    }

    // Lays a color over what is there, as much as it is solid.
    private fun put(x: Int, y: Int, color: Int) {
        val solid = color ushr 24
        val pixels = into.raw()
        val at = y * into.getWidth() + x
        if (solid == 255) {
            pixels[at] = color
            return
        }
        if (solid == 0) return
        val old = pixels[at]
        val under = (old ushr 24) * (255 - solid) / 255
        val whole = solid + under
        fun mixed(shift: Int): Int = ((color shr shift and 255) * solid + (old shr shift and 255) * under) / whole
        pixels[at] = (whole shl 24) or (mixed(16) shl 16) or (mixed(8) shl 8) or mixed(0)
    }
}
