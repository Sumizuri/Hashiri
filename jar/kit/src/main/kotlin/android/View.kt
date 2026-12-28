@file:Suppress("PackageDirectoryMismatch")

package android.view

import android.content.Context
import android.content.res.Resources
import android.graphics.drawable.Drawable
import com.notakari.hashiri.kit.Host

public interface ViewParent {
    public fun getParent(): ViewParent?
}

// Something that would be on a screen. It remembers its size and does the work it is given, and nothing is ever drawn.
public open class View(private val context: Context) {
    private var width = 0
    private var height = 0
    private var shape: ViewGroup.LayoutParams? = null
    private var padding = IntArray(4)
    private var enabled = true
    private var tag: Any? = null
    internal var parent: ViewGroup? = null

    public open fun getContext(): Context = context

    public open fun getResources(): Resources = context.getResources()

    public open fun getWidth(): Int = width

    public open fun getHeight(): Int = height

    public open fun getMeasuredWidth(): Int = width

    public open fun getMeasuredHeight(): Int = height

    public open fun getParent(): ViewParent? = parent

    public open fun getRootView(): View = parent?.getRootView() ?: this

    public open fun <T : View> findViewById(id: Int): T? = null

    public open fun getId(): Int = -1

    public open fun setId(id: Int) {}

    public open fun getTag(): Any? = tag

    public open fun setTag(value: Any?) {
        tag = value
    }

    public open fun getLayoutParams(): ViewGroup.LayoutParams? = shape

    public open fun setLayoutParams(value: ViewGroup.LayoutParams?) {
        shape = value
    }

    public open fun measure(width: Int, height: Int) {
        this.width = width and SizePart
        this.height = height and SizePart
    }

    public open fun layout(left: Int, top: Int, right: Int, bottom: Int) {
        width = right - left
        height = bottom - top
    }

    public open fun post(run: Runnable): Boolean {
        Host.main(run)
        return true
    }

    public open fun postDelayed(run: Runnable, millis: Long): Boolean {
        Host.later(millis, run, true)
        return true
    }

    public open fun setPadding(left: Int, top: Int, right: Int, bottom: Int) {
        padding = intArrayOf(left, top, right, bottom)
    }

    public open fun setPaddingRelative(start: Int, top: Int, end: Int, bottom: Int): Unit = setPadding(start, top, end, bottom)

    public open fun getPaddingStart(): Int = padding[0]

    public open fun getPaddingLeft(): Int = padding[0]

    public open fun getPaddingTop(): Int = padding[1]

    public open fun getPaddingEnd(): Int = padding[2]

    public open fun getPaddingRight(): Int = padding[2]

    public open fun getPaddingBottom(): Int = padding[3]

    public open fun isEnabled(): Boolean = enabled

    public open fun setEnabled(value: Boolean) {
        enabled = value
    }

    public open fun getVisibility(): Int = 0

    public open fun setVisibility(value: Int) {}

    public open fun setAlpha(value: Float) {}

    public open fun setTranslationX(value: Float) {}

    public open fun setTranslationY(value: Float) {}

    public open fun setBackground(value: Drawable?) {}

    public open fun setBackgroundColor(color: Int) {}

    public open fun setContentDescription(value: CharSequence?) {}

    public open fun setImportantForAccessibility(value: Int) {}

    public open fun setLayerType(kind: Int, paint: android.graphics.Paint?) {}

    public open fun setOnClickListener(value: OnClickListener?) {}

    public open fun setOnTouchListener(value: OnTouchListener?) {}

    public open fun setFocusable(value: Boolean) {}

    public open fun requestFocus(): Boolean = true

    public open fun requestLayout() {}

    public open fun invalidate() {}

    public fun interface OnClickListener {
        public fun onClick(view: View)
    }

    public fun interface OnTouchListener {
        public fun onTouch(view: View, event: MotionEvent): Boolean
    }

    public object MeasureSpec {
        public const val EXACTLY: Int = 1073741824

        @JvmStatic
        public fun makeMeasureSpec(size: Int, mode: Int): Int = (size and SizePart) or mode

        @JvmStatic
        public fun getSize(spec: Int): Int = spec and SizePart

        @JvmStatic
        public fun getMode(spec: Int): Int = spec and SizePart.inv()
    }

    private companion object {
        const val SizePart = 1073741823
    }
}

public abstract class ViewGroup(context: Context) : View(context), ViewParent {
    private val children = ArrayList<View>()
    private var onChange: OnHierarchyChangeListener? = null

    public open fun addView(view: View) {
        view.parent = this
        children += view
        onChange?.onChildViewAdded(this, view)
    }

    public open fun addView(view: View, shape: LayoutParams?) {
        view.setLayoutParams(shape)
        addView(view)
    }

    public open fun removeView(view: View?) {
        if (view == null || !children.remove(view)) return
        view.parent = null
        onChange?.onChildViewRemoved(this, view)
    }

    public open fun removeAllViews(): Unit = children.toList().forEach(::removeView)

    public open fun getChildCount(): Int = children.size

    public open fun getChildAt(at: Int): View? = children.getOrNull(at)

    public open fun setOnHierarchyChangeListener(value: OnHierarchyChangeListener?) {
        onChange = value
    }

    public interface OnHierarchyChangeListener {
        public fun onChildViewAdded(parent: View, child: View)

        public fun onChildViewRemoved(parent: View, child: View)
    }

    public open class LayoutParams(@JvmField public var width: Int, @JvmField public var height: Int)

    public open class MarginLayoutParams(width: Int, height: Int) : LayoutParams(width, height) {
        public open fun setMargins(left: Int, top: Int, right: Int, bottom: Int) {}

        public open fun setMarginStart(value: Int) {}

        public open fun setMarginEnd(value: Int) {}
    }
}

public open class Window {
    private var shape = WindowManager.LayoutParams()

    public open fun addFlags(value: Int) {}

    public open fun clearFlags(value: Int) {}

    public open fun getAttributes(): WindowManager.LayoutParams = shape

    public open fun setAttributes(value: WindowManager.LayoutParams) {
        shape = value
    }

    public open fun setBackgroundDrawable(value: Drawable?) {}

    public open fun setDimAmount(value: Float) {}

    public open fun setLayout(width: Int, height: Int) {}

    public open fun setSoftInputMode(value: Int) {}
}

public interface WindowManager {
    public open class LayoutParams : ViewGroup.LayoutParams(-1, -1) {
        @JvmField
        public var alpha: Float = 1f

        @JvmField
        public var flags: Int = 0

        @JvmField
        public var gravity: Int = 0
    }
}

public open class Display

public open class Surface

public open class MotionEvent private constructor() {
    public open fun recycle() {}

    public open class PointerCoords {
        @JvmField public var x: Float = 0f

        @JvmField public var y: Float = 0f

        @JvmField public var pressure: Float = 0f

        @JvmField public var size: Float = 0f

        @JvmField public var orientation: Float = 0f

        @JvmField public var toolMajor: Float = 0f

        @JvmField public var toolMinor: Float = 0f

        @JvmField public var touchMajor: Float = 0f

        @JvmField public var touchMinor: Float = 0f
    }

    public open class PointerProperties {
        @JvmField public var id: Int = 0

        @JvmField public var toolType: Int = 0
    }

    public companion object {
        @JvmStatic
        public fun obtain(
            down: Long, at: Long, action: Int, count: Int, who: Array<PointerProperties>, where: Array<PointerCoords>, meta: Int, buttons: Int,
            xPrecision: Float, yPrecision: Float, device: Int, edge: Int, source: Int, flags: Int,
        ): MotionEvent = MotionEvent()
    }
}
