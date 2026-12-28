package com.notakari.hashiri.browser

import com.notakari.hashiri.nowMillis
import com.notakari.hashiri.runtime.PageJob
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonElement

// The last answers of scripts that ran in a page. The same script on the same page is answered from here for 45 seconds, as the format says.
internal class RecentPages {
    private class Kept(val job: PageJob, val value: JsonElement, val until: Long)

    private val lock = Mutex()
    private var all: List<Kept> = emptyList()

    suspend fun find(job: PageJob): JsonElement? = lock.withLock {
        all = all.filter { it.until > nowMillis() }
        all.firstOrNull { it.job.same(job) }?.value
    }

    suspend fun keep(job: PageJob, value: JsonElement): Unit = lock.withLock {
        all = (all.filterNot { it.job.same(job) } + Kept(job, value, nowMillis() + KeepMillis)).takeLast(MostKept)
    }

    // How long a job may take says nothing about its answer.
    private fun PageJob.same(other: PageJob) = copy(timeoutMillis = 0) == other.copy(timeoutMillis = 0)

    private companion object {
        const val KeepMillis = 45_000L
        const val MostKept = 16
    }
}
