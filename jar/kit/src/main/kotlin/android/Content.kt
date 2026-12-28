@file:Suppress("PackageDirectoryMismatch")

package android.content

import android.app.ActivityManager
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.AssetManager
import android.content.res.Resources
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import com.notakari.hashiri.kit.StoredSettings
import java.io.File

public open class Context {
    public open fun getApplicationContext(): Context = this

    public open fun getPackageName(): String = "com.notakari.hashiri"

    public open fun getCacheDir(): File = File("/cache")

    public open fun getFilesDir(): File = File("/files")

    public open fun getExternalCacheDir(): File? = getCacheDir()

    public open fun getExternalFilesDir(kind: String?): File? = getFilesDir()

    public open fun getCodeCacheDir(): File = File("/code")

    public open fun getClassLoader(): ClassLoader = Context::class.java.classLoader

    public open fun getResources(): Resources = Resources.getSystem()

    public open fun getAssets(): AssetManager = AssetManager()

    public open fun getPackageManager(): PackageManager = PackageManager()

    public open fun getApplicationInfo(): ApplicationInfo = ApplicationInfo()

    public open fun getMainLooper(): Looper = Looper.getMainLooper()

    // Only the parts of the system an extension really asks about.
    public open fun getSystemService(name: String): Any? = when (name) {
        ACTIVITY_SERVICE -> ActivityManager()
        DISPLAY_SERVICE -> DisplayManager()
        else -> null
    }

    @Suppress("UNCHECKED_CAST")
    public open fun <T> getSystemService(kind: Class<T>): T? = when (kind) {
        ActivityManager::class.java -> ActivityManager()
        DisplayManager::class.java -> DisplayManager()
        else -> null
    } as T?

    public open fun getSharedPreferences(name: String, mode: Int): SharedPreferences = StoredSettings.of(name)

    public open fun getString(id: Int): String = ""

    public open fun startActivity(intent: Intent) {}

    public companion object {
        public const val MODE_PRIVATE: Int = 0
        public const val ACTIVITY_SERVICE: String = "activity"
        public const val DISPLAY_SERVICE: String = "display"
    }
}

public open class ContextWrapper(private val base: Context? = null) : Context() {
    public fun getBaseContext(): Context = base ?: this
}

public open class ActivityNotFoundException(message: String? = null) : RuntimeException(message)

public open class Intent(private var action: String? = null, private var data: Uri? = null) {
    private val extras = Bundle()

    public fun getAction(): String? = action

    public fun setAction(value: String?): Intent = apply { action = value }

    public fun getData(): Uri? = data

    public fun setData(value: Uri?): Intent = apply { data = value }

    public fun putExtra(name: String, value: String?): Intent = apply { extras.putString(name, value) }

    public fun getStringExtra(name: String): String? = extras.getString(name)
}

public interface DialogInterface {
    public fun dismiss()

    public fun cancel()

    public fun interface OnClickListener {
        public fun onClick(dialog: DialogInterface, which: Int)
    }

    public fun interface OnCancelListener {
        public fun onCancel(dialog: DialogInterface)
    }

    public fun interface OnDismissListener {
        public fun onDismiss(dialog: DialogInterface)
    }

    public fun interface OnShowListener {
        public fun onShow(dialog: DialogInterface)
    }
}

public interface SharedPreferences {
    public fun getAll(): Map<String, *>

    public fun getString(key: String, default: String?): String?

    public fun getStringSet(key: String, default: Set<String>?): Set<String>?

    public fun getInt(key: String, default: Int): Int

    public fun getLong(key: String, default: Long): Long

    public fun getFloat(key: String, default: Float): Float

    public fun getBoolean(key: String, default: Boolean): Boolean

    public fun contains(key: String): Boolean

    public fun edit(): Editor

    public fun registerOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener)

    public fun unregisterOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener)

    public interface OnSharedPreferenceChangeListener {
        public fun onSharedPreferenceChanged(settings: SharedPreferences, key: String?)
    }

    public interface Editor {
        public fun putString(key: String, value: String?): Editor

        public fun putStringSet(key: String, value: Set<String>?): Editor

        public fun putInt(key: String, value: Int): Editor

        public fun putLong(key: String, value: Long): Editor

        public fun putFloat(key: String, value: Float): Editor

        public fun putBoolean(key: String, value: Boolean): Editor

        public fun remove(key: String): Editor

        public fun clear(): Editor

        public fun commit(): Boolean

        public fun apply()
    }
}
