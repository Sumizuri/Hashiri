@file:Suppress("PackageDirectoryMismatch")

package android.icu.text

import java.text.CharacterIterator
import java.text.Normalizer
import java.util.Locale

public abstract class Collator : Comparator<Any?> {
    public abstract fun compare(first: String, second: String): Int

    override fun compare(first: Any?, second: Any?): Int = compare(first.toString(), second.toString())

    public open fun setStrength(value: Int) {}

    public open fun freeze(): Collator = this

    public companion object {
        public const val PRIMARY: Int = 0

        @JvmStatic
        public fun getInstance(): Collator = getInstance(Locale.getDefault())

        @JvmStatic
        public fun getInstance(locale: Locale): Collator = RuleBasedCollator(locale)
    }
}

public open class RuleBasedCollator internal constructor(locale: Locale) : Collator() {
    private val order = java.text.Collator.getInstance(locale)
    internal var strength = 2

    override fun compare(first: String, second: String): Int = order.compare(first, second)

    override fun setStrength(value: Int) {
        strength = value
        order.setStrength(value.coerceIn(0, 3))
    }

    public open fun setCaseLevel(value: Boolean) {}

    public open fun setDecomposition(value: Int) {}

    public open fun setNumericCollation(value: Boolean) {}
}

public open class Normalizer2 {
    public open fun normalize(text: CharSequence): String = Normalizer.normalize(Normalizer.normalize(text, Normalizer.Form.NFKC).lowercase(), Normalizer.Form.NFKC)

    public companion object {
        private val Only = Normalizer2()

        @JvmStatic
        public fun getNFKCCasefoldInstance(): Normalizer2 = Only
    }
}

private fun wordsOf(from: CharacterIterator): String = buildString {
    var letter = from.first()
    while (letter != CharacterIterator.DONE) {
        append(letter)
        letter = from.next()
    }
}

// Finds where letters or words end.
public open class BreakIterator private constructor(private val byWords: Boolean) {
    private var text = ""
    private var at = 0
    private var status = 0

    public open fun setText(from: CharacterIterator) {
        text = wordsOf(from)
        at = 0
    }

    public open fun setText(from: String) {
        text = from
        at = 0
    }

    public open fun first(): Int {
        at = 0
        return 0
    }

    public open fun current(): Int = at

    // Zero for spaces and signs, a hundred for numbers and two hundred for letters.
    public open fun getRuleStatus(): Int = status

    public open fun next(): Int {
        if (at >= text.length) return DONE
        val start = at
        status = kind(text[at])
        at++
        while (at < text.length && (joins(text[at]) || (byWords && status != 0 && together(start)))) at++
        return at
    }

    private fun together(start: Int): Boolean = kind(text[at]) != 0 ||
        (text[at] == '\'' && at > start && at + 1 < text.length && kind(text[at + 1]) != 0)

    private fun joins(letter: Char): Boolean = Character.isLowSurrogate(letter) || Character.getType(letter) == Character.NON_SPACING_MARK.toInt()

    private fun kind(letter: Char): Int = if (letter.isDigit()) 100 else if (letter.isLetter()) 200 else 0

    public companion object {
        public const val DONE: Int = -1

        @JvmStatic
        public fun getCharacterInstance(): BreakIterator = BreakIterator(false)

        @JvmStatic
        public fun getWordInstance(): BreakIterator = BreakIterator(true)
    }
}

// Looks for text and may treat big and small letters, and letters with marks, as the same.
public open class StringSearch(private var pattern: String, target: CharacterIterator, private val order: RuleBasedCollator) {
    private var words = wordsOf(target)
    private var overlapping = false
    private var at = DONE
    private var length = 0

    public open fun setPattern(value: String) {
        pattern = value
    }

    public open fun setTarget(value: CharacterIterator) {
        words = wordsOf(value)
        at = DONE
    }

    public open fun setOverlapping(value: Boolean) {
        overlapping = value
    }

    public open fun first(): Int = find(0)

    public open fun next(): Int = find(if (at == DONE) 0 else if (overlapping) at + 1 else at + length)

    public open fun getMatchedText(): String? = if (at == DONE) null else words.substring(at, at + length)

    private fun plain(letter: Char): String {
        val bare = Normalizer.normalize(letter.toString(), Normalizer.Form.NFD).filter { Character.getType(it) != Character.NON_SPACING_MARK.toInt() }
        return if (order.strength == Collator.PRIMARY) bare.lowercase() else letter.toString()
    }

    private fun find(from: Int): Int {
        val wanted = pattern.map(::plain).joinToString("")
        for (start in from until words.length) {
            val seen = StringBuilder()
            var end = start
            while (end < words.length && seen.length < wanted.length) seen.append(plain(words[end++]))
            if (wanted.isNotEmpty() && seen.toString() == wanted) {
                at = start
                length = end - start
                return start
            }
        }
        at = DONE
        return DONE
    }

    public companion object {
        public const val DONE: Int = -1
    }
}
