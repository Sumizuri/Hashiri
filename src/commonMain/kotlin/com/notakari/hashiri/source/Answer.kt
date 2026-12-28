package com.notakari.hashiri.source

// Why a source gave no answer, so an app can say the right thing and offer the right button.
public enum class Trouble {
    // The source has no such feature.
    NotOffered,

    // The site wants a person to pass a check first.
    BotCheck,

    // The site could not be reached.
    NoNetwork,

    // The site answered with an error.
    SiteError,

    // The source asked for a site that is not in its hosts list.
    HostNotListed,

    // The source took too long.
    TooSlow,

    // The answer did not have the shape of the format.
    Unreadable,

    // The file of the source could not be started.
    NotLoaded,

    // The source itself gave up, with a reason of its own.
    Source,
}

// What came of asking a source: the value, or the trouble with words for a person.
public sealed interface Answer<out T> {
    public data class Ok<T>(val value: T) : Answer<T>

    // The url is the address the trouble was at, such as the page with a bot check.
    public data class Problem(
        val trouble: Trouble,
        val message: String,
        val url: String? = null,
        val stack: String? = null,
    ) : Answer<Nothing>
}

public fun <T> Answer<T>.valueOrNull(): T? = (this as? Answer.Ok)?.value

// The same answer with its value changed, and a problem kept as it is.
public inline fun <T, R> Answer<T>.map(change: (T) -> R): Answer<R> = when (this) {
    is Answer.Ok -> Answer.Ok(change(value))
    is Answer.Problem -> this
}
