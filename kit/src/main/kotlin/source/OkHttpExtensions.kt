@file:JvmName("OkHttpExtensionsKt")
@file:Suppress("PackageDirectoryMismatch")

package eu.kanade.tachiyomi.network

import kotlinx.coroutines.yield
import okhttp3.Call
import okhttp3.Response

// The app waits for the answer itself, so a call is over as soon as it was made.
public suspend fun Call.await(): Response {
    yield()
    return execute()
}

public suspend fun Call.awaitSuccess(): Response {
    val response = await()
    if (!response.isSuccessful) {
        response.close()
        throw HttpException(response.code)
    }
    return response
}
