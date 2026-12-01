package com.wallpaperstudio.app.worker

import com.wallpaperstudio.app.data.local.RotationHistoryEntity
import com.wallpaperstudio.app.domain.model.RotationStrategy
import kotlin.random.Random

/**
 * Pure selection logic for Daily Wallpaper and Daily Live. Kept free of Android
 * so the duplicate-prevention and provider-balancing rules can be unit tested.
 */
object DailyRotationEngine {

    const val DUPLICATE_WINDOW_DAYS: Int = 30

    /**
     * Picks one candidate that has not been applied in the previous [windowDays].
     * Returns null when no fresh candidate exists, so the caller keeps the
     * current wallpaper instead of showing an empty or repeated one.
     */
    fun <T> pick(
        candidates: List<T>,
        recent: List<RotationHistoryEntity>,
        now: Long = System.currentTimeMillis(),
        strategy: RotationStrategy = RotationStrategy.BALANCED,
        windowDays: Int = DUPLICATE_WINDOW_DAYS,
        keyOf: (T) -> String,
        providerOf: (T) -> String,
        categoryOf: (T) -> String = { "" }
    ): T? {
        if (candidates.isEmpty()) return null
        val cutoff = now - windowDays * 86_400_000L
        val window = recent.filter { it.selectedAt >= cutoff }
        val usedKeys = window.map { it.contentHash }.toSet()
        val eligible = candidates.filterNot { keyOf(it) in usedKeys }
        if (eligible.isEmpty()) return null

        return when (strategy) {
            RotationStrategy.RANDOM -> eligible.random(Random)
            RotationStrategy.BALANCED -> {
                val counts = window.groupingBy { it.providerId }.eachCount()
                val min = eligible.minOf { counts[providerOf(it)] ?: 0 }
                eligible.filter { (counts[providerOf(it)] ?: 0) == min }.random(Random)
            }
            RotationStrategy.CATEGORY -> {
                val counts = window.groupingBy { it.category }.eachCount()
                val min = eligible.minOf { counts[categoryOf(it)] ?: 0 }
                eligible.filter { (counts[categoryOf(it)] ?: 0) == min }.random(Random)
            }
        }
    }

    /** Stable identity used in history; the URL is the best available content hash. */
    fun hash(providerId: String, remoteItemId: String): String =
        "$providerId:$remoteItemId"
}
