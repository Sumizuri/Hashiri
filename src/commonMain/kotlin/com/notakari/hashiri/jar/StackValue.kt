package com.notakari.hashiri.jar

// One value on the stack of the Java machine, kept as the JavaScript that makes it.
internal class StackValue(
    val js: String,
    val wide: Boolean = false,
    // Running it does or reads something outside, so its place among other such values matters.
    val acts: Boolean = false,
    // The variables it reads: locals from 0 up, values from another block from -1 down.
    val reads: Set<Int> = emptySet(),
    // Two sides of a comparison that a jump can use directly.
    val compared: Compared? = null,
    // The same as a plain yes or no.
    val truth: String? = null,
    val simple: Boolean = false,
)

internal class Compared(val left: String, val right: String, val kind: Kind) {
    enum class Kind { Whole, LessWhenOdd, MoreWhenOdd }

    // A number that is no number makes every comparison false, so some jumps have to be asked the other way round.
    fun jump(op: Int): String = when (op) {
        153 -> "$left===$right"
        154 -> "$left!==$right"
        155 -> if (kind == Kind.LessWhenOdd) "!($left>=$right)" else "$left<$right"
        156 -> if (kind == Kind.MoreWhenOdd) "!($left<$right)" else "$left>=$right"
        157 -> if (kind == Kind.MoreWhenOdd) "!($left<=$right)" else "$left>$right"
        else -> if (kind == Kind.LessWhenOdd) "!($left>$right)" else "$left<=$right"
    }
}
