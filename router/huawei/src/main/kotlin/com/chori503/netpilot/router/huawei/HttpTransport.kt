package com.chori503.netpilot.router.huawei

/**
 * Minimal HTTP abstraction so the Huawei protocol stays free of any networking library and can
 * be driven by a fake in tests. The app supplies a real implementation.
 */
interface HttpTransport {
    suspend fun execute(request: HttpRequest): HttpResponse
}

data class HttpRequest(
    val method: Method,
    val path: String,
    val headers: Map<String, String> = emptyMap(),
    /** URL-encoded form body for POST; null for GET. */
    val formBody: Map<String, String>? = null,
) {
    enum class Method { GET, POST }
}

data class HttpResponse(
    val statusCode: Int,
    val headers: Map<String, List<String>>,
    val body: String,
) {
    val isSuccessful: Boolean get() = statusCode in 200..299

    /** All `Set-Cookie` values, case-insensitive on the header name. */
    fun setCookies(): List<String> =
        headers.entries.firstOrNull { it.key.equals("Set-Cookie", ignoreCase = true) }?.value.orEmpty()
}

/** Thrown by a transport when the router cannot be reached at all (no HTTP response). */
class TransportException(message: String, cause: Throwable? = null) : Exception(message, cause)
