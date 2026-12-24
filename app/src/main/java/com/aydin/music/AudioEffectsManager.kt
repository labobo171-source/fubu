package com.aydin.music

import android.media.audiofx.Equalizer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer

/** Android platform DSP effects attached to Aydin's ExoPlayer audio session. */
class AudioEffectsManager(sessionId: Int) {
    private var equalizer: Equalizer? = null
    private var virtualizer: Virtualizer? = null
    private var reverb: PresetReverb? = null

    init {
        if (sessionId != 0) {
            runCatching { Equalizer(0, sessionId).also { equalizer = it } }
            runCatching { Virtualizer(0, sessionId).also { virtualizer = it } }
            runCatching { PresetReverb(0, sessionId).also { reverb = it } }
        }
    }

    fun setSpeakers(enabled: Boolean): Boolean = runCatching {
        val effect = virtualizer ?: return false
        effect.setStrength(if (enabled) 700 else 0)
        effect.enabled = enabled
        true
    }.getOrDefault(false)

    fun setSurround(enabled: Boolean): Boolean = runCatching {
        val effect = reverb ?: return false
        effect.preset = PresetReverb.PRESET_LARGEHALL
        effect.enabled = enabled
        true
    }.getOrDefault(false)

    fun setTreble(enabled: Boolean): Boolean = runCatching {
        val effect = equalizer ?: return false
        val range = effect.bandLevelRange
        val highBand = (effect.numberOfBands - 1).toShort()
        effect.setBandLevel(highBand, if (enabled) range[1] else 0)
        effect.enabled = enabled
        true
    }.getOrDefault(false)

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { virtualizer?.release() }
        runCatching { reverb?.release() }
        equalizer = null
        virtualizer = null
        reverb = null
    }
}
