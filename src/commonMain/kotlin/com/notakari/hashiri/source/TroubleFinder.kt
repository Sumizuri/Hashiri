package com.notakari.hashiri.source

import com.notakari.hashiri.browser.ChallengeCheck
import com.notakari.hashiri.net.BotCheckInTheWay
import com.notakari.hashiri.net.Exchange
import com.notakari.hashiri.net.ExchangeKind
import com.notakari.hashiri.net.ExchangeListener
import com.notakari.hashiri.runtime.CallResult
import kotlin.concurrent.atomics.AtomicReference
import kotlin.concurrent.atomics.ExperimentalAtomicApi
import kotlin.concurrent.atomics.update

// Watches the traffic of one source, so a call that failed can say what really went wrong and not only what the source wrote.
@OptIn(ExperimentalAtomicApi::class)
internal class TroubleFinder(private val next: ExchangeListener?) : ExchangeListener {
    private val seen = AtomicReference<List<Exchange>>(emptyList())

    override fun onExchange(exchange: Exchange) {
        // The bodies are not kept, as a long list can ask for many big pages.
        val small = exchange.copy(responseBody = null, note = if (isCheck(exchange)) CheckNote else exchange.note)
        seen.update { (it + small).takeLast(MostKept) }
        next?.onExchange(exchange)
    }

    // The last request since the call began tells most, as the source gave up after it. One the browser got past is not a trouble any more.
    fun explain(failure: CallResult.Failure): Answer.Problem {
        // Other requests may have ended after the one that met the check, so its own words count first.
        BotCheckInTheWay.addressIn(failure.message)?.let { return Answer.Problem(Trouble.BotCheck, failure.message, it, failure.stack) }
        val last = seen.load().lastOrNull { it.kind != ExchangeKind.Cache && it.startedAt + it.millis >= failure.startedAt }
        val status = last?.status ?: 200
        val trouble = when {
            failure.timedOut -> Trouble.TooSlow
            last == null -> Trouble.Source
            last.note == CheckNote -> Trouble.BotCheck
            last.kind == ExchangeKind.Failed && last.note.orEmpty().startsWith("browser:") -> Trouble.BotCheck
            last.kind == ExchangeKind.Failed -> Trouble.NoNetwork
            last.kind == ExchangeKind.Blocked -> Trouble.HostNotListed
            status >= 400 -> Trouble.SiteError
            else -> Trouble.Source
        }
        return Answer.Problem(trouble, failure.message, last?.request?.url?.takeIf { trouble != Trouble.Source }, failure.stack)
    }

    private fun isCheck(exchange: Exchange): Boolean =
        exchange.kind == ExchangeKind.Network && exchange.status != null &&
            ChallengeCheck.reason(exchange.status, exchange.responseHeaders, exchange.responseBody.orEmpty()) != null

    private companion object {
        const val MostKept = 40
        const val CheckNote = "bot check"
    }
}
