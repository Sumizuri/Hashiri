@file:Suppress("PackageDirectoryMismatch")

package android.graphics.drawable

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Rect

public abstract class Drawable {
    private var bounds = Rect()

    public abstract fun draw(canvas: Canvas)

    public abstract fun setAlpha(alpha: Int)

    public abstract fun setColorFilter(filter: ColorFilter?)

    public abstract fun getOpacity(): Int

    public fun getBounds(): Rect = bounds

    public open fun setBounds(left: Int, top: Int, right: Int, bottom: Int) {
        bounds = Rect(left, top, right, bottom)
    }

    public open fun getIntrinsicWidth(): Int = -1

    public open fun getIntrinsicHeight(): Int = -1

    public open fun invalidateSelf() {}
}

public open class ColorDrawable(private val color: Int) : Drawable() {
    public constructor() : this(0)

    public open fun getColor(): Int = color

    override fun draw(canvas: Canvas): Unit = canvas.drawColor(color)

    override fun setAlpha(alpha: Int) {}

    override fun setColorFilter(filter: ColorFilter?) {}

    override fun getOpacity(): Int = -3
}
