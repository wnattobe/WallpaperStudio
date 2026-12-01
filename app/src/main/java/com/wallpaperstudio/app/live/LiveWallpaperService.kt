package com.wallpaperstudio.app.live

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/**
 * Real Android live wallpaper service (WallpaperService + Engine).
 *
 * Selection is persisted in SharedPreferences before the system live-wallpaper
 * picker is launched. A WallpaperService is bound by the system and does not
 * receive the caller's extras through `getIntent()`, so reading the config from
 * preferences is the reliable path for both the preview and the installed engine.
 *
 * - Video: loops a muted video into the wallpaper surface via Media3/ExoPlayer.
 *   Playback pauses when hidden and the player is released on destroy.
 * - Effect: lightweight Canvas particle renderer with a loop that stops when hidden.
 * - Invalid video source: renders a readable message instead of a blank surface.
 */
class LiveWallpaperService : WallpaperService() {

    private val prefs: SharedPreferences
        get() = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)

    override fun onCreateEngine(): Engine {
        val kind = prefs.getString(KEY_KIND, KIND_PARTICLE) ?: KIND_PARTICLE
        val loop = prefs.getBoolean(KEY_LOOP, true)
        val motion = prefs.getFloat(KEY_MOTION, 1f)
        val mute = prefs.getBoolean(KEY_MUTE, true)
        val uri = prefs.getString(KEY_URI, null)
        return RenderEngine(loop, motion, kind, uri, mute)
    }

    companion object {
        const val PREFS_NAME = "live_wallpaper_config"
        const val KEY_KIND = "kind"
        const val KEY_URI = "uri"
        const val KEY_LOOP = "loop"
        const val KEY_MUTE = "mute"
        const val KEY_MOTION = "motion"
        const val KEY_PAUSE_ON_BATTERY = "pause_on_battery"

        const val KIND_VIDEO = "video"
        const val KIND_PARTICLE = "particle"
        const val KIND_GRADIENT = "gradient"

        /** Persist the engine configuration before opening the system preview. */
        fun saveConfig(
            context: Context,
            kind: String,
            videoUri: String? = null,
            loop: Boolean = true,
            motion: Float = 1f,
            pauseOnBattery: Boolean = true,
            mute: Boolean = true
        ) {
            context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit().apply {
                putString(KEY_KIND, kind)
                if (videoUri.isNullOrBlank()) remove(KEY_URI) else putString(KEY_URI, videoUri)
                putBoolean(KEY_LOOP, loop)
                putBoolean(KEY_MUTE, mute)
                putFloat(KEY_MOTION, motion)
                putBoolean(KEY_PAUSE_ON_BATTERY, pauseOnBattery)
                apply()
            }
        }
    }

    private inner class RenderEngine(
        initialLoop: Boolean,
        initialMotion: Float,
        initialKind: String,
        initialUri: String?,
        initialMute: Boolean
    ) : Engine() {

        private var loop = initialLoop
        private var motionIntensity = initialMotion
        private var kind = initialKind
        private var videoUri = initialUri
        private var mute = initialMute
        private var pauseOnBattery = prefs.getBoolean(KEY_PAUSE_ON_BATTERY, true)

        private var player: ExoPlayer? = null
        private var visible = false
        private var errorMessage: String? = null
        private val uiHandler = Handler(Looper.getMainLooper())
        private var isEffect = kind == KIND_PARTICLE || kind == KIND_GRADIENT

        /**
         * One reusable renderer per engine. The previous code built a fresh
         * ParticleEffectRenderer (and a fresh Paint) inside every frame, which
         * allocated on the 30 Hz render loop and created GC churn while the
         * wallpaper was visible — pure wasted battery. The renderer now lives
         * with the engine and only its parameters are refreshed.
         */
        private val particleRenderer = ParticleEffectRenderer(motionIntensity, kind == KIND_GRADIENT)

        /**
         * A running engine is NOT re-created when the user picks another effect
         * or a new video for the already-installed wallpaper, so the engine
         * follows the persisted configuration itself.
         */
        private val configListener =
            SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> reloadConfig() }

        /** Re-evaluate pause/resume when the system battery saver is toggled. */
        private val powerSaveReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (visible) onVisibilityChanged(true)
            }
        }

        init {
            prefs.registerOnSharedPreferenceChangeListener(configListener)
            try {
                androidx.core.content.ContextCompat.registerReceiver(
                    this@LiveWallpaperService,
                    powerSaveReceiver,
                    IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                    androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
                )
            } catch (e: IllegalArgumentException) {
                // Some OEM builds reject the registration; the wallpaper still
                // re-evaluates battery saver on the next visibility change.
            }
        }

        private val frameCallback = object : Runnable {
            override fun run() {
                if (!visible) return
                if (errorMessage != null || isEffect) {
                    drawCanvasFrame()
                    uiHandler.postDelayed(this, 33L) // ~30 fps, only while visible
                }
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            if (!visible) {
                uiHandler.removeCallbacks(frameCallback)
                pausePlayback()
                return
            }
            if (pauseOnBatterySaver()) {
                errorMessage = "Pil tasarrufu açık; canlı duvar kâğıdı duraklatıldı."
            } else {
                errorMessage = null
            }
            if (errorMessage != null) {
                pausePlayback()
                // Draw the explanation instead of leaving a stale/blank surface.
                if (surfaceHolder?.surface?.isValid == true) startFrameLoop()
                return
            }
            if (isEffect || player != null && !videoUri.isNullOrBlank()) {
                uiHandler.removeCallbacks(frameCallback)
                uiHandler.post(frameCallback)
                startPlayback()
            }
        }

        override fun onSurfaceCreated(holder: SurfaceHolder) {
            super.onSurfaceCreated(holder)
            if (videoUri.isNullOrBlank()) {
                if (!isEffect) {
                    errorMessage = "Video seçilmedi. Canlı ekrandan bir video seçin."
                    if (visible) startFrameLoop()
                }
                return
            }
            if (isEffect) {
                if (visible) startFrameLoop()
            } else {
                ensurePlayer(holder)
                if (visible) startPlayback()
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            pausePlayback()
            uiHandler.removeCallbacks(frameCallback)
        }

        override fun onDestroy() {
            uiHandler.removeCallbacks(frameCallback)
            prefs.unregisterOnSharedPreferenceChangeListener(configListener)
            try {
                unregisterReceiver(powerSaveReceiver)
            } catch (e: IllegalArgumentException) {
                // Receiver was never registered.
            }
            player?.release()
            player = null
            super.onDestroy()
        }

        /** Apply a newly persisted kind/video/loop/motion without restarting the service. */
        private fun reloadConfig() {
            val newKind = prefs.getString(KEY_KIND, KIND_PARTICLE) ?: KIND_PARTICLE
            val newUri = prefs.getString(KEY_URI, null)
            val newLoop = prefs.getBoolean(KEY_LOOP, true)
            val newMute = prefs.getBoolean(KEY_MUTE, true)
            val newMotion = prefs.getFloat(KEY_MOTION, 1f)
            val newPauseOnBattery = prefs.getBoolean(KEY_PAUSE_ON_BATTERY, true)
            val pauseChanged = newPauseOnBattery != pauseOnBattery
            pauseOnBattery = newPauseOnBattery
            if (newKind == kind && newUri == videoUri && newLoop == loop &&
                newMotion == motionIntensity && newMute == mute && !pauseChanged
            ) {
                return
            }
            if (pauseChanged) {
                // Battery-saver pausing is evaluated in onVisibilityChanged; a
                // pref-only change must re-evaluate even if nothing else moved.
                if (visible) onVisibilityChanged(true)
            }
            val muteChangedOnly = newKind == kind && newUri == videoUri &&
                newLoop == loop && newMotion == motionIntensity && newMute != mute
            if (muteChangedOnly) {
                mute = newMute
                player?.volume = if (mute) 0f else 1f
                return
            }
            kind = newKind
            videoUri = newUri
            loop = newLoop
            motionIntensity = newMotion
            mute = newMute
            isEffect = kind == KIND_PARTICLE || kind == KIND_GRADIENT
            particleRenderer.update(motionIntensity, kind == KIND_GRADIENT)
            errorMessage = null
            uiHandler.removeCallbacks(frameCallback)
            player?.release()
            player = null
            if (!visible) return
            val holder = surfaceHolder ?: return
            when {
                isEffect -> startFrameLoop()
                videoUri.isNullOrBlank() -> {
                    errorMessage = "Video seçilmedi. Canlı ekrandan bir video seçin."
                    startFrameLoop()
                }
                else -> {
                    ensurePlayer(holder)
                    startPlayback()
                }
            }
        }

        private fun startFrameLoop() {
            uiHandler.removeCallbacks(frameCallback)
            uiHandler.post(frameCallback)
        }

        private fun pauseOnBatterySaver(): Boolean {
            if (!pauseOnBattery) return false
            val power = getSystemService(POWER_SERVICE) as? PowerManager ?: return false
            return power.isPowerSaveMode
        }

        private fun ensurePlayer(holder: SurfaceHolder) {
            if (player != null || videoUri.isNullOrBlank()) return
            val uri = Uri.parse(videoUri)
            if (uri.scheme != "content" && uri.scheme != "file" && uri.scheme != "android.resource") {
                errorMessage = "Geçersiz video adresi."
                if (visible) startFrameLoop()
                return
            }
            val p = ExoPlayer.Builder(this@LiveWallpaperService).build().apply {
                setVideoSurface(holder.surface)
                playWhenReady = visible
                repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
                volume = if (mute) 0f else 1f
                setMediaItem(MediaItem.fromUri(uri))
                addListener(object : Player.Listener {
                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        errorMessage = "Video oynatılamadı: ${error.message ?: "bilinmeyen hata"}"
                        playWhenReady = false
                        if (visible) startFrameLoop()
                    }
                })
                prepare()
            }
            player = p
        }

        private fun startPlayback() {
            player?.playWhenReady = true
        }

        private fun pausePlayback() {
            player?.playWhenReady = false
        }

        private fun drawCanvasFrame() {
            val holder = surfaceHolder ?: return
            val canvas: Canvas = try {
                holder.lockCanvas() ?: return
            } catch (_: Exception) {
                return
            }
            try {
                val w = holder.surfaceFrame.width()
                val h = holder.surfaceFrame.height()
                val message = errorMessage
                if (message != null) {
                    ErrorRenderer.draw(canvas, w, h, message)
                } else {
                    particleRenderer.draw(canvas, w, h)
                }
            } finally {
                try {
                    holder.unlockCanvasAndPost(canvas)
                } catch (_: Exception) {
                    // Surface was destroyed between lock and post; frame is discarded.
                }
            }
        }
    }

    /** Lightweight particle drift — cheap, no per-frame allocation churn. */
    private class ParticleEffectRenderer(
        private var intensity: Float = 1f,
        private var gradientMode: Boolean = false
    ) {
        private val paint = Paint().apply { isAntiAlias = true }

        fun update(intensity: Float, gradientMode: Boolean) {
            this.intensity = intensity
            this.gradientMode = gradientMode
        }

        fun draw(canvas: Canvas, w: Int, h: Int) {
            val speed = w.coerceAtLeast(720) * 0.000012f * intensity.coerceIn(0.1f, 2.5f)
            val t = (SystemClock.uptimeMillis() % 8000L) / 1000f
            canvas.drawColor(if (gradientMode) Color.rgb(9, 18, 38) else Color.rgb(11, 15, 26))
            repeat(24) { i ->
                val seed = (i * 97 + 13).toFloat()
                val driftX = t * speed * 3f
                val driftY = t * speed * 8f
                val x = ((seed * 31f + driftX) % (w + 80f)) - 40f
                val y = (((seed * 17f + driftY) % (h + 40f)) - 20f)
                val hue = if (i % 2 == 0) 0xFF7C5CFF.toInt() else 0xFF00D4FF.toInt()
                paint.color = hue
                val r = 3f + (i % 3) * 2f
                canvas.drawCircle(wrapX(x, w), y, r, paint)
            }
        }

        private fun wrapX(x: Float, w: Int): Float = ((x % w) + w) % w
    }

    private object ErrorRenderer {
        private val paint = Paint().apply {
            isAntiAlias = true
            color = Color.rgb(243, 244, 250)
            textAlign = Paint.Align.CENTER
            textSize = 40f
        }

        fun draw(canvas: Canvas, w: Int, h: Int, message: String) {
            canvas.drawColor(Color.rgb(11, 15, 26))
            paint.textSize = (w.coerceAtMost(h) / 18f).coerceIn(28f, 52f)
            val lines = message.chunked(28)
            val lineHeight = paint.textSize * 1.4f
            val startY = h / 2f - (lines.size - 1) * lineHeight / 2f
            lines.forEachIndexed { index, line ->
                canvas.drawText(line, w / 2f, startY + index * lineHeight, paint)
            }
        }
    }
}
