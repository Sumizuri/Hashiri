@file:Suppress("PackageDirectoryMismatch")

package android.app

import android.content.Context
import android.content.ContextWrapper
import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.view.Display
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import com.notakari.hashiri.kit.Host

public open class Application : ContextWrapper() {
    // No screen of the app is ever shown to an extension, so nobody hears of one.
    public open fun registerActivityLifecycleCallbacks(callbacks: ActivityLifecycleCallbacks) {}

    public open fun unregisterActivityLifecycleCallbacks(callbacks: ActivityLifecycleCallbacks) {}

    public interface ActivityLifecycleCallbacks {
        public fun onActivityCreated(activity: Activity, state: Bundle?)

        public fun onActivityStarted(activity: Activity)

        public fun onActivityResumed(activity: Activity)

        public fun onActivityPaused(activity: Activity)

        public fun onActivityStopped(activity: Activity)

        public fun onActivitySaveInstanceState(activity: Activity, state: Bundle)

        public fun onActivityDestroyed(activity: Activity)
    }
}

// Extensions carry a screen that opens links. Nothing here ever shows one.
public open class Activity : ContextWrapper() {
    private val app by lazy { Application() }

    protected open fun onCreate(state: Bundle?) {}

    public open fun getIntent(): Intent = Intent()

    public open fun finish() {}

    public open fun getApplication(): Application = app

    public open fun isFinishing(): Boolean = false

    public open fun isDestroyed(): Boolean = false

    public open fun getWindow(): Window = Window()

    public open fun runOnUiThread(run: Runnable): Unit = Host.main(run)
}

public open class ActivityManager {
    public open fun getMemoryInfo(into: MemoryInfo) {}

    public open fun isLowRamDevice(): Boolean = false

    public open class MemoryInfo {
        @JvmField
        public var totalMem: Long = 8L shl 30

        @JvmField
        public var availMem: Long = 4L shl 30

        @JvmField
        public var lowMemory: Boolean = false
    }
}

// A window that never shows. It only remembers whether it would be open.
public open class Dialog(private val context: Context, theme: Int) : DialogInterface {
    private var open = false
    private var window = Window()
    private var onDismiss: DialogInterface.OnDismissListener? = null
    private var onCancel: DialogInterface.OnCancelListener? = null
    private var onShow: DialogInterface.OnShowListener? = null

    public constructor(context: Context) : this(context, 0)

    public open fun getContext(): Context = context

    public open fun getWindow(): Window = window

    public open fun isShowing(): Boolean = open

    public open fun setContentView(view: View) {}

    public open fun setContentView(view: View, shape: ViewGroup.LayoutParams?) {}

    public open fun setCancelable(value: Boolean) {}

    public open fun setCanceledOnTouchOutside(value: Boolean) {}

    public open fun setTitle(value: CharSequence?) {}

    public open fun setOnDismissListener(value: DialogInterface.OnDismissListener?) {
        onDismiss = value
    }

    public open fun setOnCancelListener(value: DialogInterface.OnCancelListener?) {
        onCancel = value
    }

    public open fun setOnShowListener(value: DialogInterface.OnShowListener?) {
        onShow = value
    }

    public open fun show() {
        open = true
        onShow?.onShow(this)
    }

    override fun dismiss() {
        if (!open) return
        open = false
        onDismiss?.onDismiss(this)
    }

    override fun cancel() {
        onCancel?.onCancel(this)
        dismiss()
    }
}

public open class Presentation(context: Context, private val display: Display) : Dialog(context) {
    public open fun getDisplay(): Display = display
}

public open class AlertDialog protected constructor(context: Context) : Dialog(context) {
    private val buttons = HashMap<Int, Button>()

    public open fun getButton(which: Int): Button = buttons.getOrPut(which) { Button(getContext()) }

    public open fun setMessage(value: CharSequence?) {}

    public open fun setView(view: View?) {}

    public open class Builder(private val context: Context) {
        private var onDismiss: DialogInterface.OnDismissListener? = null
        private var onCancel: DialogInterface.OnCancelListener? = null

        public constructor(context: Context, theme: Int) : this(context)

        public open fun getContext(): Context = context

        public open fun setTitle(value: CharSequence?): Builder = this

        public open fun setMessage(value: CharSequence?): Builder = this

        public open fun setView(view: View?): Builder = this

        public open fun setCancelable(value: Boolean): Builder = this

        public open fun setPositiveButton(text: Int, listener: DialogInterface.OnClickListener?): Builder = this

        public open fun setPositiveButton(text: CharSequence?, listener: DialogInterface.OnClickListener?): Builder = this

        public open fun setNegativeButton(text: Int, listener: DialogInterface.OnClickListener?): Builder = this

        public open fun setNegativeButton(text: CharSequence?, listener: DialogInterface.OnClickListener?): Builder = this

        public open fun setNeutralButton(text: Int, listener: DialogInterface.OnClickListener?): Builder = this

        public open fun setNeutralButton(text: CharSequence?, listener: DialogInterface.OnClickListener?): Builder = this

        public open fun setOnDismissListener(value: DialogInterface.OnDismissListener?): Builder = apply { onDismiss = value }

        public open fun setOnCancelListener(value: DialogInterface.OnCancelListener?): Builder = apply { onCancel = value }

        public open fun create(): AlertDialog = AlertDialog(context).also {
            it.setOnDismissListener(onDismiss)
            it.setOnCancelListener(onCancel)
        }

        public open fun show(): AlertDialog = create().also { it.show() }
    }
}
