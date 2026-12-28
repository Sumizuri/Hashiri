package com.notakari.hashiri.net

import kotlin.concurrent.Volatile

// The paces a source asked for. Many sources make a new request manager for each request, so managers with the same limit keep one pace together.
internal class Paces {
    private class Pace(val gapMillis: Long, val pacer: Pacer)

    @Volatile
    private var all: List<Pace> = emptyList()

    // The number of the pace, which the script hands back with each request. Zero means as fast as it likes.
    fun place(gapMillis: Long): Int {
        if (gapMillis <= 0) return 0
        if (all.none { it.gapMillis == gapMillis }) all = all + Pace(gapMillis, Pacer(gapMillis))
        return all.indexOfFirst { it.gapMillis == gapMillis } + 1
    }

    operator fun get(place: Int): Pacer? = all.getOrNull(place - 1)?.pacer
}
