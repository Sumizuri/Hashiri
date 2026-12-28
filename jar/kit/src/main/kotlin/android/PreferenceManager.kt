@file:Suppress("PackageDirectoryMismatch")

package android.preference

import android.content.Context
import android.content.SharedPreferences

public object PreferenceManager {
    @JvmStatic
    public fun getDefaultSharedPreferences(context: Context): SharedPreferences = context.getSharedPreferences(context.getPackageName() + "_preferences", 0)
}
