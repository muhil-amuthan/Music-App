package com.muhil.music.media

import android.media.audiofx.Equalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class EqualizerBand(val hz: Int, val millibels: Int)
data class EqualizerState(
    val available: Boolean = false,
    val enabled: Boolean = false,
    val bands: List<EqualizerBand> = emptyList(),
    val minimum: Int = -600,
    val maximum: Int = 600,
    val message: String = "Start playing a song to use the equalizer."
)

@Singleton
class IsaiEqualizer @Inject constructor() {
    private var effect: Equalizer? = null
    private var sessionId = 0
    private val _state = MutableStateFlow(EqualizerState())
    val state = _state.asStateFlow()

    fun attach(id: Int) {
        if (id <= 0 || id == sessionId) return
        release()
        sessionId = id
        try {
            effect = Equalizer(0, id).also { it.setEnabled(false) }
            refresh()
        } catch (_: Exception) {
            effect?.release()
            effect = null
            _state.value = EqualizerState(message = "Equalizer is unavailable on this device.")
        }
    }

    fun setEnabled(enabled: Boolean) = handle { check(it.setEnabled(enabled) == android.media.audiofx.AudioEffect.SUCCESS) }
    fun reset() = handle { equalizer ->
        repeat(equalizer.numberOfBands.toInt()) { equalizer.setBandLevel(it.toShort(), 0.toShort()) }
    }
    fun setBand(index: Int, millibels: Int) = handle { equalizer ->
        if (index in 0 until equalizer.numberOfBands.toInt()) {
            val bounds = equalizer.bandLevelRange
            equalizer.setBandLevel(index.toShort(),
                millibels.coerceIn(maxOf(-600, bounds[0].toInt()), minOf(600, bounds[1].toInt())).toShort())
        }
    }

    private fun handle(action: (Equalizer) -> Unit) {
        val equalizer = effect ?: return
        try { action(equalizer); refresh() }
        catch (_: Exception) { release(); _state.value = EqualizerState(message = "Audio effects are unavailable on this device.") }
    }

    private fun refresh() {
        val equalizer = effect ?: return
        val bounds = equalizer.bandLevelRange
        _state.value = EqualizerState(available = true, enabled = equalizer.enabled,
            bands = (0 until equalizer.numberOfBands.toInt()).map { EqualizerBand(equalizer.getCenterFreq(it.toShort()) / 1000, equalizer.getBandLevel(it.toShort()).toInt()) },
            minimum = maxOf(-600, bounds[0].toInt()), maximum = minOf(600, bounds[1].toInt()), message = "")
    }

    fun release() {
        runCatching { effect?.release() }
        effect = null
        sessionId = 0
        _state.value = EqualizerState()
    }
}
