@file:Suppress("PackageDirectoryMismatch")

package android.text.method

public interface MovementMethod

public open class LinkMovementMethod : MovementMethod {
    public companion object {
        private val Only = LinkMovementMethod()

        @JvmStatic
        public fun getInstance(): MovementMethod = Only
    }
}

public interface TransformationMethod

public open class PasswordTransformationMethod : TransformationMethod {
    public companion object {
        private val Only = PasswordTransformationMethod()

        @JvmStatic
        public fun getInstance(): PasswordTransformationMethod = Only
    }
}
