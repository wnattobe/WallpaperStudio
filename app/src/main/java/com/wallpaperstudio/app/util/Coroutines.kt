package com.wallpaperstudio.app.util

import kotlinx.coroutines.CancellationException

/**
 * `runCatching` also swallows [CancellationException], which breaks structured
 * concurrency: a cancelled search or WorkManager job would be reported as a
 * provider failure and could keep doing work after its scope was cancelled.
 *
 * Use this everywhere a suspending block needs result-style error handling.
 */
suspend inline fun <T> suspendRunCatching(
    crossinline block: suspend () -> T
): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Throwable) {
    Result.failure(e)
}
