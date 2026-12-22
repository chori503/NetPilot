package com.chori503.netpilot.core.network

import com.chori503.netpilot.router.huawei.HttpRequest
import com.chori503.netpilot.router.huawei.HttpResponse
import com.chori503.netpilot.router.huawei.HttpTransport
import com.chori503.netpilot.router.huawei.TransportException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * HTTP transport for talking to a router on the LAN, over the plain `java.net` stack so it needs
 * no third-party dependency. It never follows redirects (the HG8245 uses a 200 "Waiting..." page
 * rather than a 3xx) and never reuses a global cookie store, so each adapter owns its session.
 *
 * Cleartext HTTP must be permitted for the router's address in the app's network security config;
 * this transport does not weaken TLS for any other host.
 */
class JdkHttpTransport(
    private val baseUrl: String,
    private val connectTimeoutMs: Int = 8_000,
    private val readTimeoutMs: Int = 10_000,
) : HttpTransport {

    override suspend fun execute(request: HttpRequest): HttpResponse = withContext(Dispatchers.IO) {
        val connection = (URL(baseUrl + request.path).openConnection() as HttpURLConnection).apply {
            requestMethod = request.method.name
            instanceFollowRedirects = false
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            useCaches = false
            request.headers.forEach(::setRequestProperty)
        }
        try {
            request.formBody?.let { body ->
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                connection.outputStream.use { it.write(body.toFormBody().toByteArray(Charsets.UTF_8)) }
            }
            val status = connection.responseCode
            val stream = if (status in 200..399) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            HttpResponse(statusCode = status, headers = connection.headerFields.filterKeys { it != null }, body = text)
        } catch (io: IOException) {
            throw TransportException("Could not reach router at $baseUrl", io)
        } finally {
            connection.disconnect()
        }
    }

    private fun Map<String, String>.toFormBody(): String = entries.joinToString("&") { (k, v) ->
        "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
    }
}
