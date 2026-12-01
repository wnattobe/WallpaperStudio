package com.wallpaperstudio.app.data.prefs

import android.content.Context
import com.wallpaperstudio.app.domain.model.RotationStage
import com.wallpaperstudio.app.domain.model.RotationStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Persisted, non-secret facts about the last rotation attempt. */
class RotationStatusStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "rotation_status", Context.MODE_PRIVATE
    )

    private val _status = MutableStateFlow(read())
    val status: StateFlow<RotationStatus> = _status.asStateFlow()

    fun read(): RotationStatus = RotationStatus(
        stage = runCatching {
            RotationStage.valueOf(prefs.getString(KEY_STAGE, RotationStage.IDLE.name) ?: "")
        }.getOrDefault(RotationStage.IDLE),
        ok = prefs.getBoolean(KEY_OK, false),
        at = prefs.getLong(KEY_AT, 0L),
        message = prefs.getString(KEY_MESSAGE, "").orEmpty()
            .ifBlank { "Henüz otomatik değişim çalışmadı." },
        providerId = prefs.getString(KEY_PROVIDER, "").orEmpty(),
        itemId = prefs.getString(KEY_ITEM, "").orEmpty(),
        target = prefs.getString(KEY_TARGET, "").orEmpty()
    )

    fun update(
        stage: RotationStage,
        message: String,
        ok: Boolean = false,
        providerId: String = "",
        itemId: String = "",
        target: String = ""
    ): RotationStatus {
        val status = RotationStatus(
            stage = stage, ok = ok, at = System.currentTimeMillis(),
            message = message, providerId = providerId, itemId = itemId, target = target
        )
        prefs.edit()
            .putString(KEY_STAGE, stage.name)
            .putBoolean(KEY_OK, ok)
            .putLong(KEY_AT, status.at)
            .putString(KEY_MESSAGE, message)
            .putString(KEY_PROVIDER, providerId)
            .putString(KEY_ITEM, itemId)
            .putString(KEY_TARGET, target)
            .apply()
        _status.value = status
        return status
    }

    private companion object {
        const val KEY_STAGE = "stage"
        const val KEY_OK = "ok"
        const val KEY_AT = "at"
        const val KEY_MESSAGE = "message"
        const val KEY_PROVIDER = "provider"
        const val KEY_ITEM = "item"
        const val KEY_TARGET = "target"
    }
}
