package com.wallpaperstudio.app.live

import android.content.Context

/**
 * The configuration of the installed live wallpaper.
 *
 * It is persisted in the same SharedPreferences the [LiveWallpaperService] reads,
 * so the app can restore the user's chosen effect/video after a restart and the
 * running wallpaper follows changes immediately (the service listens for edits).
 */
data class LiveConfig(
    val kind: String = LiveWallpaperService.KIND_PARTICLE,
    val videoUri: String? = null,
    val loop: Boolean = true,
    val mute: Boolean = true,
    val motion: Float = 1f,
    val pauseOnBattery: Boolean = true
) {
    val isEffect: Boolean
        get() = kind == LiveWallpaperService.KIND_PARTICLE || kind == LiveWallpaperService.KIND_GRADIENT

    val hasVideo: Boolean get() = !videoUri.isNullOrBlank()

    /** Short human label for the currently selected mode. */
    val label: String
        get() = when {
            isEffect && kind == LiveWallpaperService.KIND_GRADIENT -> "Nabız Gradient"
            isEffect -> "Biyolüminesans"
            hasVideo -> "Video duvar kâğıdı"
            else -> "Video seçilmedi"
        }
}

object LiveConfigStore {

    fun read(context: Context): LiveConfig {
        val prefs = context.getSharedPreferences(LiveWallpaperService.PREFS_NAME, Context.MODE_PRIVATE)
        return LiveConfig(
            kind = prefs.getString(LiveWallpaperService.KEY_KIND, LiveWallpaperService.KIND_PARTICLE)
                ?: LiveWallpaperService.KIND_PARTICLE,
            videoUri = prefs.getString(LiveWallpaperService.KEY_URI, null),
            loop = prefs.getBoolean(LiveWallpaperService.KEY_LOOP, true),
            mute = prefs.getBoolean(LiveWallpaperService.KEY_MUTE, true),
            motion = prefs.getFloat(LiveWallpaperService.KEY_MOTION, 1f),
            pauseOnBattery = prefs.getBoolean(LiveWallpaperService.KEY_PAUSE_ON_BATTERY, true)
        )
    }

    fun write(context: Context, config: LiveConfig) {
        context.getSharedPreferences(LiveWallpaperService.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .apply {
                putString(LiveWallpaperService.KEY_KIND, config.kind)
                val uri = config.videoUri
                if (uri.isNullOrBlank()) remove(LiveWallpaperService.KEY_URI)
                else putString(LiveWallpaperService.KEY_URI, uri)
                putBoolean(LiveWallpaperService.KEY_LOOP, config.loop)
                putBoolean(LiveWallpaperService.KEY_MUTE, config.mute)
                putFloat(LiveWallpaperService.KEY_MOTION, config.motion)
                putBoolean(LiveWallpaperService.KEY_PAUSE_ON_BATTERY, config.pauseOnBattery)
            }
            .apply()
    }
}
