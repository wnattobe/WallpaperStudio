package com.wallpaperstudio.app.credentials

import com.wallpaperstudio.app.domain.model.MuseumSourceId
import com.wallpaperstudio.app.util.suspendRunCatching
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * The single place provider credentials live at runtime.
 *
 * Keys are decrypted from [ApiKeyStore] into process memory on start and after
 * every change, so provider code can ask for a key synchronously while the UI
 * only ever sees [ApiProviderState] with a masked value. Saving or deleting a key
 * updates [states] and [activeSources] reactively and calls [onSourcesChanged],
 * so the museum graph rebuilds its provider list and the gallery, the filters and
 * the daily rotation pick the change up without a reinstall.
 */
class ApiCredentialRepository(
    private val store: ApiKeyStore,
    private val healthStore: ApiProviderHealthStore,
    private val tester: ApiProviderConnectionTester,
    private val onSourcesChanged: () -> Unit = {}
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Plaintext keys, process memory only; never exposed through [states]. */
    private val keys = ConcurrentHashMap<ApiProviderId, String>()

    private val configured = MutableStateFlow<Set<ApiProviderId>>(emptySet())
    private val masked = MutableStateFlow<Map<ApiProviderId, String>>(emptyMap())
    private val health = MutableStateFlow<Map<String, ProviderHealth>>(emptyMap())
    private val loaded = MutableStateFlow(false)

    /** True once the encrypted store has been read (prevents a "no key" flash). */
    val ready: StateFlow<Boolean> = loaded

    /** Every provider with its derived status, for the Provider Manager UI. */
    val states: StateFlow<List<ApiProviderState>> =
        combine(configured, masked, health) { ids, masks, facts ->
            buildProviderStates(ids, masks, facts)
        }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    /** Museum sources usable right now (key present, or no key needed at all). */
    val activeSources: StateFlow<List<MuseumSourceId>> =
        configured
            .map { ids ->
                ApiProviderId.entries
                    .filter { provider ->
                        !provider.isBlocked && (!provider.requiresKey || provider in ids)
                    }
                    .map { it.museumSource }
            }
            .stateIn(
                scope,
                SharingStarted.Eagerly,
                ApiProviderId.entries
                    .filter { !it.isBlocked && !it.requiresKey }
                    .map { it.museumSource }
            )

    init {
        scope.launch {
            healthStore.health.collect { facts -> health.value = facts }
        }
        scope.launch {
            load()
            loaded.value = true
        }
    }

    /**
     * Keys for building the provider list. Data-layer only: screens must never
     * call this, they observe [states].
     */
    fun configuredKeys(): Map<ApiProviderId, String> = keys.toMap()

    /** Stores (or replaces) a key, then immediately verifies it for real. */
    suspend fun save(provider: ApiProviderId, apiKey: String): ApiTestResult {
        val clean = apiKey.trim()
        if (clean.isEmpty()) {
            return ApiTestResult(false, ApiErrorKind.INVALID_KEY, "API anahtarı boş olamaz.")
        }
        if (clean.any { it.isWhitespace() }) {
            return ApiTestResult(
                false,
                ApiErrorKind.INVALID_KEY,
                "API anahtarı boşluk içeremez; kopyalarken fazladan karakter almış olabilirsin."
            )
        }
        // Verify the candidate BEFORE activating it: a key that answers 401/403
        // must never join the catalog or the rotation pool. A network failure is
        // not proof of a bad key, so it is still stored as "unverified".
        val verification = tester.test(provider, clean)
        if (verification.kind == ApiErrorKind.INVALID_KEY) {
            healthStore.record(provider.key, verification, hasKey = keys.containsKey(provider))
            return verification
        }
        store.put(provider.key, clean)
        keys[provider] = clean
        healthStore.record(provider.key, verification, hasKey = true)
        publish()
        onSourcesChanged()
        return verification
    }

    /** Runs a real request with the stored key (or with none when not required). */
    suspend fun test(provider: ApiProviderId): ApiTestResult {
        val result = tester.test(provider, keys[provider])
        healthStore.record(provider.key, result, hasKey = keys.containsKey(provider))
        return result
    }

    /** Removes the key; the provider is disabled, nothing else is touched. */
    suspend fun delete(provider: ApiProviderId) {
        store.delete(provider.key)
        keys.remove(provider)
        publish()
        onSourcesChanged()
    }

    private suspend fun load() {
        // Every ciphertext is decrypted exactly once on cold start.
        val entries = suspendRunCatching { store.readAll() }.getOrDefault(emptyMap())
        entries.forEach { (raw, value) ->
            val provider = ApiProviderId.fromKey(raw) ?: return@forEach
            if (value.isNotBlank()) keys[provider] = value
        }
        publish()
        onSourcesChanged()
    }

    private fun publish() {
        val ids = keys.keys.toSet()
        configured.value = ids
        masked.value = keys.mapValues { (_, value) -> maskApiKey(value) }
    }
}
