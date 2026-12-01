package com.wallpaperstudio.app.worker

import kotlinx.coroutines.CancellationException

/** Bounded, resumable discovery; a used first page must not exhaust a provider. */
object RotationCandidatePager {
    data class Page<T>(val items: List<T>, val hasMore: Boolean)
    data class Scan<T>(
        val items: List<T>,
        val nextPage: Int,
        val pagesRead: Int,
        val failure: Exception? = null
    )

    suspend fun <T> collect(
        startPage: Int,
        keyOf: (T) -> String,
        eligible: (T) -> Boolean,
        maxPages: Int = 6,
        minCandidates: Int = 4,
        fetch: suspend (Int) -> Page<T>
    ): Scan<T> {
        require(maxPages > 0 && minCandidates > 0)
        var page = startPage.coerceAtLeast(0)
        val visited = mutableSetOf<Int>()
        val candidates = linkedMapOf<String, T>()
        var failure: Exception? = null
        while (visited.size < maxPages && page !in visited) {
            val result = try {
                fetch(page)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                failure = e
                break // Keep this page as the cursor so a transient error is retried.
            }
            visited += page
            result.items.filter(eligible).forEach { candidates.putIfAbsent(keyOf(it), it) }
            page = if (result.hasMore) page + 1 else 0
            if (candidates.size >= minCandidates) break
        }
        return Scan(candidates.values.toList(), page, visited.size, failure)
    }
}
