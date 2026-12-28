@file:Suppress("PackageDirectoryMismatch")

package android.hardware.display

import android.view.Display
import android.view.Surface

// Pages are drawn by the app's own browser, so their picture can not be sent to another screen.
public open class DisplayManager {
    public open fun createVirtualDisplay(name: String, width: Int, height: Int, density: Int, surface: Surface?, flags: Int): VirtualDisplay? = null
}

public open class VirtualDisplay {
    public open fun getDisplay(): Display = Display()

    public open fun release() {}
}
