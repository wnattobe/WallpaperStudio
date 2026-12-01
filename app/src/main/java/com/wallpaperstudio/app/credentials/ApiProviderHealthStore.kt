package com.wallpaperstudio.app.credentials

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.apiProviderHealthStore: DataStore<Preferences> by
    preferencesDataStore(name = "api_provider_health")

/**
 * Persists non-secret provider health (last attempt, last success, last error).
 *
 * Only status facts live here — never a key, a prefix of a key or a request URL
 * that contains one.
 */
class ApiProviderHealthStore(context: Context) {

    private val store = context.applicationContext.apiProviderHealthStore

    val health: Flow<Map<String, ProviderHealth>> = store.data.map { prefs ->
        ApiProviderId.entries.mapNotNull { provider ->
            val prefix = "${provider.key}_"
            val attempt = prefs[longPreferencesKey(prefix + KEY_ATTEMPT)]
            val success = prefs[longPreferencesKey(prefix + KEY_SUCCESS)]
            val error = prefs[stringPreferencesKey(prefix + KEY_ERROR)]
            val kind = prefs[stringPreferencesKey(prefix + KEY_KIND)]
                ?.let { name -> runCatching { ApiErrorKind.valueOf(name) }.getOrNull() }
            val ever = prefs[booleanPreferencesKey(prefix + KEY_EVER)] ?: false
            if (attempt == null && success == null && error == null && !ever) {
                null
            } else {
                provider.key to ProviderHealth(
                    lastAttemptAt = attempt,
                    lastSuccessAt = success,
                    lastError = error,
                    lastErrorKind = kind,
                    everConfigured = ever
                )
            }
        }.toMap()
    }

    suspend fun record(providerKey: String, result: ApiTestResult, hasKey: Boolean) {
        store.edit { prefs ->
            val prefix = "${providerKey}_"
            prefs[longPreferencesKey(prefix + KEY_ATTEMPT)] = result.at
            if (result.ok) {
                prefs[longPreferencesKey(prefix + KEY_SUCCESS)] = result.at
                prefs.remove(stringPreferencesKey(prefix + KEY_ERROR))
                prefs.remove(stringPreferencesKey(prefix + KEY_KIND))
            } else {
                prefs[stringPreferencesKey(prefix + KEY_ERROR)] = result.message.take(200)
                result.kind?.let { prefs[stringPreferencesKey(prefix + KEY_KIND)] = it.name }
            }
            if (hasKey) prefs[booleanPreferencesKey(prefix + KEY_EVER)] = true
        }
    }

    suspend fun setEverConfigured(providerKey: String, configured: Boolean) {
        store.edit { prefs ->
            if (configured) {
                prefs[booleanPreferencesKey("${providerKey}_$KEY_EVER")] = true
            } else {
                prefs.remove(booleanPreferencesKey("${providerKey}_$KEY_EVER"))
            }
        }
    }

    private companion object {
        const val KEY_ATTEMPT = "attempt"
        const val KEY_SUCCESS = "success"
        const val KEY_ERROR = "error"
        const val KEY_KIND = "kind"
        const val KEY_EVER = "ever_configured"
    }
}
