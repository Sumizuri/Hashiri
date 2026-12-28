@file:Suppress("PackageDirectoryMismatch")

package android.text.style

import android.text.TextPaint

public abstract class CharacterStyle {
    public abstract fun updateDrawState(paint: TextPaint)
}

public abstract class MetricAffectingSpan : CharacterStyle() {
    public abstract fun updateMeasureState(paint: TextPaint)
}
