package io.github.boulea7.cloudbreath.spatial

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import com.pico.spatial.ui.platform.LocalAudioEffectPlayer
import com.pico.spatial.ui.platform.SpatialAudioEffectPlayer
import com.pico.spatial.ui.platform.SpatialSoundEffect

/**
 * UI commit sound feedback via the PICO system spatial effect player
 * (`LocalAudioEffectPlayer`). These are short system UI sounds (selection /
 * click / close / success), not bundled audio assets; the app's own content
 * audio (three CC0 soundscapes + phase bell + completion jingle) lives in
 * [io.github.boulea7.cloudbreath.audio.AmbientMixer] and is registered in
 * `ASSET_CREDITS.md`.
 *
 * Invoke only on deliberate pinch/button commits — never on hover. Every call
 * is defensive because the audio local may be a no-op outside the PICO runtime.
 */
class SpatialAudioCuePlayer(
    private val uiAudioPlayer: SpatialAudioEffectPlayer,
) {
    fun playCommitCue() {
        playSystemSafe(SpatialSoundEffect.StateSuccess)
    }

    fun playSelectionCue() {
        playSystemSafe(SpatialSoundEffect.StateSelected)
    }

    fun playClickCue() {
        playSystemSafe(SpatialSoundEffect.OpClick)
    }

    fun playCloseCue() {
        playSystemSafe(SpatialSoundEffect.OpClose)
    }

    fun release() {
        // The system player is owned by the composition/runtime; nothing to free.
    }

    private fun playSystemSafe(effect: SpatialSoundEffect) {
        try {
            uiAudioPlayer.playSystem(effect)
        } catch (_: Throwable) {
            // Gracefully no-op when audio service is unavailable.
        }
    }
}

@Composable
fun rememberSpatialAudioCuePlayer(): SpatialAudioCuePlayer {
    val uiAudioPlayer = LocalAudioEffectPlayer.current
    val cuePlayer = remember(uiAudioPlayer) { SpatialAudioCuePlayer(uiAudioPlayer) }
    DisposableEffect(cuePlayer) {
        onDispose { cuePlayer.release() }
    }
    return cuePlayer
}
