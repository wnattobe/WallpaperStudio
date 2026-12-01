package com.wallpaperstudio.app.museum

import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Thrown when a museum endpoint answers with a non-2xx status.
 *
 * [retryable] marks the transient statuses (rate limiting and server errors) so
 * the fetcher can back off instead of hammering a provider. [retryAfterMillis]
 * carries the provider's own `Retry-After` hint when it sent one.
 */
class MuseumHttpException(
    val url: String,
    val status: Int,
    val retryAfterMillis: Long? = null
) : IOException("HTTP $status for ${Redaction.of(url)}") {
    val retryable: Boolean get() = status == 429 || status in 500..599
}

/**
 * Minimal HTTP text fetcher for the museum JSON APIs.
 *
 * Backed by a single shared [OkHttpClient] so the six providers reuse one
 * connection pool and one dispatcher, rather than opening a fresh
 * `HttpURLConnection` per document. The dispatcher caps total in-flight requests
 * and requests per host, which keeps the gallery polite to each museum; retries
 * with exponential backoff are limited to the transient statuses a provider can
 * actually recover from, and cancelling the calling coroutine cancels the call.
 */
interface HttpFetcher {
    /** @param headers extra request headers (some museum APIs require an app-identifying one). */
    suspend fun getText(url: String, headers: Map<String, String> = emptyMap()): String

    /** Binary download on the SAME shared client, cancellable with the caller. */
    suspend fun getBytes(url: String, headers: Map<String, String> = emptyMap()): ByteArray

    /**
     * Streams a full-size image straight into [target] on that shared client:
     * no `HttpURLConnection`, no whole-file ByteArray, and the socket is closed
     * when the calling coroutine is cancelled.
     */
    suspend fun downloadToFile(
        url: String,
        target: File,
        headers: Map<String, String> = emptyMap(),
        onProgress: (Float) -> Unit = {}
    )
}

/** Real network fetcher over OkHttp. */
class UrlFetcher(
    private val userAgent: String = DEFAULT_USER_AGENT,
    private val connectTimeoutMs: Long = 15_000,
    private val readTimeoutMs: Long = 25_000,
    private val maxRetries: Int = 2
) : HttpFetcher {

    /** Shared pool dispatcher: at most 12 in flight, 3 per museum host. */
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(connectTimeoutMs, TimeUnit.MILLISECONDS)
            .readTimeout(readTimeoutMs, TimeUnit.MILLISECONDS)
            .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
            .dispatcher(
                Dispatcher().apply {
                    maxRequests = 12
                    maxRequestsPerHost = 3
                }
            )
            .retryOnConnectionFailure(true)
            .build()
    }

    override suspend fun getText(url: String, headers: Map<String, String>): String {
        var attempt = 0
        while (true) {
            attempt++
            try {
                return fetchOnce(url, headers)
            } catch (e: MuseumHttpException) {
                // Only retry transient server/rate-limit responses. A 4xx such as
                // 404 must fail immediately, and a true network outage should
                // surface fast instead of waiting through repeated timeouts.
                if (!e.retryable || attempt > maxRetries) throw e
                // A provider can ask for days via Retry-After; never let that
                // stall a background rotation past WorkManager's budget.
                val wait = (e.retryAfterMillis ?: backoffMillis(attempt))
                    .coerceIn(0L, MAX_RETRY_DELAY_MS)
                delay(wait)
            }
        }
    }

    override suspend fun getBytes(url: String, headers: Map<String, String>): ByteArray =
        suspendCancellableCoroutine { continuation ->
            val builder = Request.Builder().url(url).get().header("User-Agent", userAgent)
            headers.forEach { (name, value) -> builder.header(name, value) }
            val call = client.newCall(builder.build())
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (!continuation.isCancelled) continuation.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { resp ->
                        if (!resp.isSuccessful) {
                            val retryAfter = resp.header("Retry-After")?.toLongOrNull()?.times(1000L)
                            if (!continuation.isCancelled) continuation.resumeWithException(
                                MuseumHttpException(url, resp.code, retryAfter)
                            )
                            return
                        }
                        val bytes = resp.body?.bytes() ?: ByteArray(0)
                        if (!continuation.isCancelled) continuation.resume(bytes)
                    }
                }
            })
        }

    override suspend fun downloadToFile(
        url: String,
        target: File,
        headers: Map<String, String>,
        onProgress: (Float) -> Unit
    ): Unit = suspendCancellableCoroutine { continuation ->
        val builder = Request.Builder().url(url).get().header("User-Agent", userAgent)
        headers.forEach { (name, value) -> builder.header(name, value) }
        val call = client.newCall(builder.build())
        continuation.invokeOnCancellation { call.cancel() }

        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                target.delete()
                if (!continuation.isCancelled) continuation.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { resp ->
                    try {
                        if (!resp.isSuccessful) {
                            val retryAfter = resp.header("Retry-After")?.toLongOrNull()?.times(1000L)
                            target.delete()
                            if (!continuation.isCancelled) continuation.resumeWithException(
                                MuseumHttpException(url, resp.code, retryAfter)
                            )
                            return
                        }
                        val contentType = resp.header("Content-Type").orEmpty()
                        if (contentType.contains("text/html") || contentType.contains("application/json")) {
                            target.delete()
                            if (!continuation.isCancelled) continuation.resumeWithException(
                                IOException("Görsel yerine HTML/JSON yanıt geldi ($contentType)")
                            )
                            return
                        }
                        val body = resp.body ?: throw IOException("Boş yanıt gövdesi")
                        val total = body.contentLength()
                        val buffer = ByteArray(64 * 1024)
                        var written = 0L
                        var cancelled = false
                        body.byteStream().use { input ->
                            FileOutputStream(target).use { output ->
                                while (!cancelled) {
                                    val read = input.read(buffer)
                                    if (read <= 0) break
                                    if (continuation.isCancelled) {
                                        cancelled = true
                                        break
                                    }
                                    output.write(buffer, 0, read)
                                    written += read
                                    if (total > 0) {
                                        onProgress((written.toFloat() / total).coerceIn(0f, 0.99f))
                                    }
                                }
                                output.flush()
                            }
                        }
                        if (cancelled) {
                            target.delete()
                        } else if (!continuation.isCancelled) {
                            continuation.resume(Unit)
                        }
                        Unit
                    } catch (e: IOException) {
                        target.delete()
                        if (!continuation.isCancelled) continuation.resumeWithException(e)
                        Unit
                    }
                }
            }
        })
    }

    private suspend fun fetchOnce(url: String, headers: Map<String, String>): String =
        suspendCancellableCoroutine { continuation ->
            val builder = Request.Builder()
                .url(url)
                .get()
                .header("User-Agent", userAgent)
                .header("Accept", "application/json, text/plain;q=0.8")
            // Overwrite — never append — so a request carries exactly one set of
            // the provider-required headers.
            headers.forEach { (name, value) -> builder.header(name, value) }

            val call = client.newCall(builder.build())
            continuation.invokeOnCancellation { call.cancel() }

            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (!continuation.isCancelled) continuation.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { resp ->
                        if (!resp.isSuccessful) {
                            val retryAfter = resp.header("Retry-After")?.toLongOrNull()
                                ?.times(1000L)
                            if (!continuation.isCancelled) {
                                continuation.resumeWithException(
                                    MuseumHttpException(url, resp.code, retryAfter)
                                )
                            }
                            return
                        }
                        val body = resp.body?.string().orEmpty()
                        if (!continuation.isCancelled) continuation.resume(body)
                    }
                }
            })
        }

    private fun backoffMillis(attempt: Int): Long =
        (300L shl (attempt - 1).coerceIn(0, 4)).coerceAtMost(4_000L)

    companion object {
        /** Upper bound for a provider-supplied Retry-After (15 seconds). */
        const val MAX_RETRY_DELAY_MS = 15_000L
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/124.0 Mobile Safari/537.36"
    }
}

/**
 * In-memory LRU cache in front of a fetcher. The Met API needs one request per
 * object, so paging back and forth would otherwise re-download identical
 * documents.
 */
class CachingFetcher(
    private val delegate: HttpFetcher,
    private val maxEntries: Int = 300,
    /** Approximate heap budget for cached JSON (each UTF-16 char ~= 2 bytes). */
    private val maxBytes: Long = 8L * 1024 * 1024
) : HttpFetcher {

    /** Access-order map so the first key is the least recently used entry. */
    private val cache = LinkedHashMap<String, String>(64, 0.75f, true)
    private var cachedBytes = 0L

    override suspend fun getText(url: String, headers: Map<String, String>): String {
        val key = if (headers.isEmpty()) url else url + headers.entries.joinToString("|") { "${it.key}=${it.value}" }
        synchronized(cache) { cache[key] }?.let { return it }
        val body = delegate.getText(url, headers)
        synchronized(cache) {
            cache.put(key, body)?.let { cachedBytes -= sizeOf(it) }
            cachedBytes += sizeOf(body)
            while (cache.isNotEmpty() && (cache.size > maxEntries || cachedBytes > maxBytes)) {
                val eldest = cache.keys.first()
                cachedBytes -= sizeOf(cache.remove(eldest)!!)
            }
        }
        return body
    }

    private fun sizeOf(value: String): Long = value.length * 2L

    override suspend fun getBytes(url: String, headers: Map<String, String>): ByteArray =
        delegate.getBytes(url, headers)

    override suspend fun downloadToFile(
        url: String,
        target: File,
        headers: Map<String, String>,
        onProgress: (Float) -> Unit
    ) = delegate.downloadToFile(url, target, headers, onProgress)
}
