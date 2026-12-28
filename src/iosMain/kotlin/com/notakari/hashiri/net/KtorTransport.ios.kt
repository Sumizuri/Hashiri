package com.notakari.hashiri.net

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.cookies.HttpCookies

internal actual fun platformClient(): HttpClient = HttpClient(Darwin) {
    // Cookies are kept by the client itself, so the system does not add its own.
    engine {
        configureSession {
            setHTTPCookieStorage(null)
            setHTTPShouldSetCookies(false)
        }
    }
    followRedirects = false
    expectSuccess = false
    install(HttpCookies)
}
