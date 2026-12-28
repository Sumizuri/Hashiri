package com.notakari.hashiri.jar

import com.dokar.quickjs.QuickJs
import com.notakari.hashiri.runtime.Shelf
import kotlin.concurrent.Volatile
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Remembers which code an extension used and keeps it ready to run for the next start.
internal class PackKeeper(
    private val shelf: Shelf,
    private val name: String,
    private val mark: String,
    private val path: () -> ClassPath,
) {
    @Volatile
    private var pack = CodePack(mark, emptyList())
    private val saving = Mutex()
    private val used = LinkedHashSet<String>()
    private var noted = 0
    private var waiting: Job? = null

    suspend fun load(): List<ByteArray> {
        val kept = runCatching { shelf.read(name) }.getOrNull()?.let(CodePack::read)?.takeIf { it.mark == mark } ?: return emptyList()
        pack = kept
        return kept.parts.map { it.code }
    }

    // What was kept does not run here, so it is made again.
    fun forget() {
        pack = CodePack(mark, emptyList())
    }

    fun use(name: String) {
        used += name
    }

    // Saves a little later and away from the extension, so nobody waits for it. Newer code puts it off again.
    fun saveSoon() {
        if (used.size == noted) return
        noted = used.size
        val names = used.toList()
        waiting?.cancel()
        waiting = Background.launch {
            delay(Pause)
            withContext(NonCancellable) {
                saving.withLock { save(names) }
            }
        }
    }

    private suspend fun save(names: List<String>) {
        val fresh = names - pack.names
        if (fresh.isEmpty()) return
        val all = pack.parts.size >= MostParts
        val js = QuickJs.create(Dispatchers.Default)
        try {
            val part = CodePack.make(if (all) pack.names + fresh else fresh, ClassWriter(path()), js)
            pack = CodePack(mark, if (all) listOf(part) else pack.parts + part)
        } finally {
            js.close()
        }
        shelf.write(name, pack.bytes())
    }

    private companion object {
        const val Pause = 3000L
        const val MostParts = 8
        val Background = CoroutineScope(SupervisorJob() + Dispatchers.Default + CoroutineExceptionHandler { _, _ -> })
    }
}
