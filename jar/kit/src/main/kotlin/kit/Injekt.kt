@file:JvmName("InjektKt")
@file:Suppress("PackageDirectoryMismatch")

package uy.kohesive.injekt

import uy.kohesive.injekt.api.InjektScope

// Hands out the few things of the app an extension asks for.
public val Injekt: InjektScope = InjektScope()
