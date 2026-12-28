@file:Suppress("PackageDirectoryMismatch")

package android.widget

import android.content.Context
import android.graphics.drawable.Drawable
import android.text.Editable
import android.text.TextWatcher
import android.text.method.MovementMethod
import android.text.method.TransformationMethod
import android.view.View
import android.view.ViewGroup

public open class TextView(context: Context) : View(context) {
    private val text = Editable.Plain()
    private val watchers = ArrayList<TextWatcher>()
    private var error: CharSequence? = null
    private var hint: CharSequence? = null

    internal val written: Editable get() = text

    public open fun getText(): CharSequence = text

    public open fun setText(value: CharSequence?) {
        val old = text.toString()
        val new = value?.toString().orEmpty()
        watchers.toList().forEach { it.beforeTextChanged(old, 0, old.length, new.length) }
        text.put(new)
        watchers.toList().forEach { it.onTextChanged(new, 0, old.length, new.length) }
        watchers.toList().forEach { it.afterTextChanged(text) }
    }

    public open fun addTextChangedListener(value: TextWatcher) {
        watchers += value
    }

    public open fun removeTextChangedListener(value: TextWatcher) {
        watchers -= value
    }

    public open fun getError(): CharSequence? = error

    public open fun setError(value: CharSequence?) {
        error = value
    }

    public open fun getHint(): CharSequence? = hint

    public open fun setHint(value: CharSequence?) {
        hint = value
    }

    public open fun getCurrentTextColor(): Int = -16777216

    public open fun setTextColor(color: Int) {}

    public open fun setTextSize(size: Float) {}

    public open fun setGravity(value: Int) {}

    public open fun setInputType(type: Int) {}

    public open fun getInputType(): Int = 1

    public open fun setSingleLine(value: Boolean) {}

    public open fun setMaxLines(value: Int) {}

    public open fun setHorizontallyScrolling(value: Boolean) {}

    public open fun setTextIsSelectable(value: Boolean) {}

    public open fun setMovementMethod(value: MovementMethod?) {}

    public open fun setTransformationMethod(value: TransformationMethod?) {}

    public open fun getSelectionStart(): Int = text.length

    public open fun getSelectionEnd(): Int = text.length
}

public open class EditText(context: Context) : TextView(context) {
    override fun getText(): Editable = written

    public open fun setSelection(at: Int) {}

    public open fun setSelection(from: Int, to: Int) {}

    public open fun selectAll() {}
}

public open class Button(context: Context) : TextView(context)

public open class ImageView(context: Context) : View(context) {
    public open fun setImageDrawable(value: Drawable?) {}

    public open fun setImageBitmap(value: android.graphics.Bitmap?) {}
}

public open class FrameLayout(context: Context) : ViewGroup(context) {
    public open class LayoutParams(width: Int, height: Int) : MarginLayoutParams(width, height) {
        @JvmField
        public var gravity: Int = -1

        public constructor(width: Int, height: Int, gravity: Int) : this(width, height) {
            this.gravity = gravity
        }
    }
}

public open class LinearLayout(context: Context) : ViewGroup(context) {
    public open fun setOrientation(value: Int) {}

    public open fun setGravity(value: Int) {}

    public open class LayoutParams(width: Int, height: Int) : MarginLayoutParams(width, height) {
        public constructor(width: Int, height: Int, weight: Float) : this(width, height)
    }
}

public class Toast private constructor() {
    public fun show() {}

    public fun cancel() {}

    public companion object {
        public const val LENGTH_SHORT: Int = 0
        public const val LENGTH_LONG: Int = 1

        @JvmStatic
        public fun makeText(context: Context, text: CharSequence, length: Int): Toast = Toast()
    }
}
