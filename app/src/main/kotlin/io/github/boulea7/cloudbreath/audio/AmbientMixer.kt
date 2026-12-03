package io.github.boulea7.cloudbreath.audio

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import io.github.boulea7.cloudbreath.core.CloudbreathSettings

/** Fade durations (ms) — mirror CloudbreathTokens audio constants. */
private const val FADE_IN_MS: Long = 800L
private const val FADE_RESUME_MS: Long = 400L
private const val FADE_OUT_MS: Long = 600L
private const val FADE_STEP_MS: Long = 30L
private const val COMPLETE_VOLUME: Float = 0.55f

/**
 * Mixes the three bundled CC0 ambient soundscape channels (rain / forest birds /
 * wind) plus the phase bell and completion jingle (SPEC §7).
 *
 * Each ambient channel owns one looping [MediaPlayer] opened from
 * `assets/audio/` via an [AssetFileDescriptor] (`.ogg` is in `noCompress` so
 * `openFd` is valid). Channels are independent: any subset can play at once
 * (mixing) with independent volumes. Fades are driven by the main-looper
 * [Handler] so session start gets the mandated 800 ms fade-in and completion
 * fades out before resetting the loop position.
 *
 * Every audio call is defensive: on a device without an audio service or when
 * an asset cannot be opened the mixer stays silent and the breathing flow
 * (cloud + text + countdown) remains fully usable. The mixer is owned by the
 * application-scoped controller and never holds an Activity reference; the
 * bounded set of five players is reused across sessions (no per-recomposition
 * or per-session native leak during the 30-minute soak).
 */
class AmbientMixer(private val appContext: Context) {

    private val mainHandler: Handler = Handler(Looper.getMainLooper())

    private val channels: Map<AmbientChannel, LoopChannel> =
        AmbientChannel.entries.associateWith { LoopChannel(it) }

    private var cuePlayer: MediaPlayer? = null
    private var completePlayer: MediaPlayer? = null
    private var cueVolume: Float = CloudbreathSettings.DEFAULT_CUE_VOLUME

    /** Start every enabled channel with an 800 ms fade-in (session start). */
    fun startSession(settings: CloudbreathSettings) {
        cueVolume = settings.cueVolume
        channels[AmbientChannel.RAIN]?.fadeIn(settings.rain.volume, settings.rain.enabled)
        channels[AmbientChannel.BIRDS]?.fadeIn(settings.birds.volume, settings.birds.enabled)
        channels[AmbientChannel.WIND]?.fadeIn(settings.wind.volume, settings.wind.enabled)
    }

    /** Pause all channels immediately, preserving loop positions (pause). */
    fun pauseAll() {
        channels.values.forEach { it.pauseNow() }
    }

    /** Resume channels that are enabled, with a short fade back to their volume. */
    fun resumeAll(settings: CloudbreathSettings) {
        cueVolume = settings.cueVolume
        channels[AmbientChannel.RAIN]?.resumeFade(settings.rain.volume, settings.rain.enabled)
        channels[AmbientChannel.BIRDS]?.resumeFade(settings.birds.volume, settings.birds.enabled)
        channels[AmbientChannel.WIND]?.resumeFade(settings.wind.volume, settings.wind.enabled)
    }

    /** Fade every channel out and reset positions (natural completion / end). */
    fun fadeOutAndResetAll() {
        channels.values.forEach { it.fadeOutAndReset() }
    }

    /**
     * Live settings sync while a session is active (or in READY, where it only
     * updates stored volumes so the next start uses them). Enabling a channel
     * mid-session fades it in; disabling fades it out and resets it.
     */
    fun updateSettings(settings: CloudbreathSettings, sessionActive: Boolean) {
        cueVolume = settings.cueVolume
        syncChannel(AmbientChannel.RAIN, settings.rain.enabled, settings.rain.volume, sessionActive)
        syncChannel(AmbientChannel.BIRDS, settings.birds.enabled, settings.birds.volume, sessionActive)
        syncChannel(AmbientChannel.WIND, settings.wind.enabled, settings.wind.volume, sessionActive)
    }

    /** Play the soft phase-transition bell at the configured cue volume. */
    fun playCue() {
        playOneShot(CUE_ASSET, cueVolume.coerceIn(0f, 1f), isCue = true)
    }

    /** Play the CC0 completion jingle at a gentle fixed level. */
    fun playComplete() {
        playOneShot(COMPLETE_ASSET, COMPLETE_VOLUME, isCue = false)
    }

    /** Release all native players (application shutdown / tests). */
    fun release() {
        mainHandler.removeCallbacksAndMessages(null)
        channels.values.forEach { it.release() }
        runCatching { cuePlayer?.release() }
        runCatching { completePlayer?.release() }
        cuePlayer = null
        completePlayer = null
    }

    private fun syncChannel(
        channel: AmbientChannel,
        enabled: Boolean,
        volume: Float,
        sessionActive: Boolean,
    ) {
        val ch = channels[channel] ?: return
        ch.targetVolume = volume.coerceIn(0f, 1f)
        if (!sessionActive) return
        if (enabled) {
            if (!ch.isSounding) ch.fadeIn(volume, true)
            else ch.setVolumeLive(volume)
        } else {
            ch.fadeOutAndReset()
        }
    }

    private fun playOneShot(assetPath: String, volume: Float, isCue: Boolean) {
        try {
            val existing = if (isCue) cuePlayer else completePlayer
            val player = existing ?: openPlayer(assetPath, looping = false)?.also { mp ->
                if (isCue) cuePlayer = mp else completePlayer = mp
            } ?: return
            val v = volume.coerceIn(0f, 1f)
            player.setVolume(v, v)
            player.seekTo(0)
            player.start()
        } catch (_: Throwable) {
            // Audio unavailable / player race: the visual rhythm channel carries on.
        }
    }

    private fun openPlayer(assetPath: String, looping: Boolean): MediaPlayer? {
        var afd: AssetFileDescriptor? = null
        return try {
            afd = appContext.assets.openFd(assetPath)
            val mp = MediaPlayer()
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            mp.isLooping = looping
            mp.prepare()
            mp
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { afd?.close() }
        }
    }

    /** One looping soundscape channel with fade helpers. */
    private inner class LoopChannel(private val channel: AmbientChannel) {
        var targetVolume: Float = CloudbreathSettings.DEFAULT_AMBIENT_VOLUME
            set(value) {
                field = value.coerceIn(0f, 1f)
            }

        var isSounding: Boolean = false
            private set

        private var player: MediaPlayer? = null
        private var currentVolume: Float = targetVolume
        private var fadeToken: Int = 0

        fun fadeIn(volume: Float, enabled: Boolean) {
            targetVolume = volume
            if (!enabled) {
                pauseNow()
                return
            }
            val mp = ensurePlayer() ?: return
            cancelFade()
            try {
                currentVolume = 0f
                mp.setVolume(0f, 0f)
                if (!mp.isPlaying) mp.start()
                isSounding = true
                fadeVolume(0f, targetVolume, FADE_IN_MS)
            } catch (_: Throwable) {
                isSounding = false
            }
        }

        fun resumeFade(volume: Float, enabled: Boolean) {
            targetVolume = volume
            if (!enabled) {
                pauseNow()
                return
            }
            val mp = ensurePlayer() ?: return
            cancelFade()
            try {
                if (!mp.isPlaying) mp.start()
                isSounding = true
                fadeVolume(currentVolume, targetVolume, FADE_RESUME_MS)
            } catch (_: Throwable) {
                isSounding = false
            }
        }

        fun pauseNow() {
            cancelFade()
            isSounding = false
            val mp = player ?: return
            try {
                if (mp.isPlaying) mp.pause()
            } catch (_: Throwable) {
                // Ignore player state races.
            }
        }

        fun fadeOutAndReset() {
            val mp = player
            if (mp == null) {
                isSounding = false
                return
            }
            cancelFade()
            fadeVolume(currentVolume, 0f, FADE_OUT_MS) {
                isSounding = false
                currentVolume = 0f
                try {
                    if (mp.isPlaying) mp.pause()
                    mp.seekTo(0)
                } catch (_: Throwable) {
                    // Ignore.
                }
            }
        }

        fun setVolumeLive(volume: Float) {
            targetVolume = volume
            currentVolume = volume.coerceIn(0f, 1f)
            if (!isSounding) return
            try {
                player?.setVolume(currentVolume, currentVolume)
            } catch (_: Throwable) {
                // Ignore.
            }
        }

        fun release() {
            cancelFade()
            isSounding = false
            runCatching { player?.release() }
            player = null
        }

        private fun ensurePlayer(): MediaPlayer? {
            player?.let { return it }
            val mp = openPlayer(channel.assetPath, looping = true) ?: return null
            try {
                mp.setVolume(targetVolume, targetVolume)
            } catch (_: Throwable) {
                // Volume set is best-effort.
            }
            currentVolume = targetVolume
            player = mp
            return mp
        }

        private fun cancelFade() {
            fadeToken += 1
        }

        private fun fadeVolume(
            from: Float,
            to: Float,
            durationMs: Long,
            onComplete: (() -> Unit)? = null,
        ) {
            val token = ++fadeToken
            val startUptime = SystemClock.uptimeMillis()
            val step = object : Runnable {
                override fun run() {
                    if (token != fadeToken) return
                    val elapsed = SystemClock.uptimeMillis() - startUptime
                    val t = (elapsed.toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
                    val v = from + (to - from) * t
                    currentVolume = v
                    try {
                        player?.setVolume(v, v)
                    } catch (_: Throwable) {
                        // Ignore mid-fade player races.
                    }
                    if (t < 1f) {
                        mainHandler.postDelayed(this, FADE_STEP_MS)
                    } else {
                        onComplete?.invoke()
                    }
                }
            }
            mainHandler.post(step)
        }
    }

    companion object {
        const val CUE_ASSET: String = "audio/cue_bell.ogg"
        const val COMPLETE_ASSET: String = "audio/complete_jingle.ogg"
    }
}

/** The three mixable ambient channels and their bundled CC0 asset paths. */
enum class AmbientChannel(val assetPath: String) {
    RAIN("audio/ambient_rain.ogg"),
    BIRDS("audio/ambient_birds.ogg"),
    WIND("audio/ambient_wind.ogg"),
}
