package com.wallpaperstudio.app.credentials

/** Why the most recent connection test failed. */
enum class ApiErrorKind(val label: String) {
    INVALID_KEY("Geçersiz API anahtarı"),
    UNAUTHORIZED("Yetkisiz erişim"),
    RATE_LIMITED("İstek sınırı aşıldı"),
    SERVER_ERROR("Sağlayıcı sunucusu hata verdi"),
    NETWORK("Ağa ulaşılamadı"),
    INVALID_RESPONSE("Beklenmeyen API yanıtı");

    /** Provider status shown while the last attempt is the newest fact. */
    fun toStatus(): ApiConnectionStatus = when (this) {
        RATE_LIMITED -> ApiConnectionStatus.RATE_LIMITED
        SERVER_ERROR -> ApiConnectionStatus.UNAVAILABLE
        else -> ApiConnectionStatus.FAILED
    }
}

/**
 * Provider status surfaced by the Provider Manager.
 *
 * Nothing here is optimistic: [CONNECTED] is only ever reached after a real
 * request succeeded, and a provider that requires a key is never reported as
 * connected just because it was configured.
 */
enum class ApiConnectionStatus(val label: String) {
    CONNECTED("Bağlı"),
    KEY_REQUIRED("Anahtar gerekli"),
    NOT_CONFIGURED("Yapılandırılmadı"),
    UNVERIFIED("Test edilmedi"),
    FAILED("Bağlantı başarısız"),
    RATE_LIMITED("İstek sınırı"),
    UNAVAILABLE("Geçici olarak kullanılamıyor"),

    /** Keyless provider: operational without any configuration. */
    READY("Anahtar gerekmez");

    val isHealthy: Boolean get() = this == CONNECTED || this == READY
}

/** Persisted, non-secret health facts about one provider. */
data class ProviderHealth(
    val lastAttemptAt: Long? = null,
    val lastSuccessAt: Long? = null,
    val lastError: String? = null,
    val lastErrorKind: ApiErrorKind? = null,
    /** A key was stored at some point (drives the "not configured" state). */
    val everConfigured: Boolean = false
)

/**
 * Derives the displayed status. Pure so it can be unit tested and so the same
 * rule is used by the list, the detail screen and the gallery chips.
 */
fun statusFor(
    requiresKey: Boolean,
    hasKey: Boolean,
    health: ProviderHealth
): ApiConnectionStatus {
    if (requiresKey && !hasKey) {
        return if (health.everConfigured) {
            ApiConnectionStatus.NOT_CONFIGURED
        } else {
            ApiConnectionStatus.KEY_REQUIRED
        }
    }
    val failedAfterSuccess = health.lastErrorKind != null &&
        (health.lastAttemptAt ?: 0L) >= (health.lastSuccessAt ?: 0L)
    if (failedAfterSuccess) return health.lastErrorKind!!.toStatus()
    if (health.lastSuccessAt != null) return ApiConnectionStatus.CONNECTED
    // A key is present but has never been tested: say so instead of claiming a
    // connection. Keyless providers need no configuration at all.
    return if (requiresKey) ApiConnectionStatus.UNVERIFIED else ApiConnectionStatus.READY
}

/** Everything the Provider Manager UI may know about a provider (never a key). */
data class ApiProviderState(
    val id: ApiProviderId,
    val status: ApiConnectionStatus,
    val hasKey: Boolean,
    /** Masked form such as `••••••••••••8F2A`; null when no key is stored. */
    val maskedKey: String?,
    val lastSuccessAt: Long?,
    val lastError: String?,
    val lastAttemptAt: Long? = null
)

/** Builds the list the UI observes. Pure, so the mapping is unit tested. */
fun buildProviderStates(
    configured: Set<ApiProviderId>,
    masked: Map<ApiProviderId, String>,
    health: Map<String, ProviderHealth>
): List<ApiProviderState> = ApiProviderId.entries.map { provider ->
    val facts = health[provider.key] ?: ProviderHealth()
    ApiProviderState(
        id = provider,
        status = statusFor(provider.requiresKey, provider in configured, facts),
        hasKey = provider in configured,
        maskedKey = masked[provider],
        lastSuccessAt = facts.lastSuccessAt,
        lastError = facts.lastError,
        lastAttemptAt = facts.lastAttemptAt
    )
}

/**
 * Masks a stored key for display: twelve bullets plus the last four characters.
 * The full value never leaves the repository.
 */
fun maskApiKey(key: String): String = "••••••••••••" + key.trim().takeLast(4)

/** Outcome of one real connection test. */
data class ApiTestResult(
    val ok: Boolean,
    val kind: ApiErrorKind? = null,
    val message: String,
    val sampleRecords: Int = 0,
    val at: Long = System.currentTimeMillis()
)
