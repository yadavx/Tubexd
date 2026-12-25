package com.example.player

import android.content.Context
import android.media.audiofx.Equalizer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EqBand(
    val index: Short,
    val frequencyLabel: String,
    val levelMb: Short
)

data class EqPreset(
    val id: String,
    val label: String,
    val normalizedOffsets: List<Float>
)

val BuiltInEqPresets = listOf(
    EqPreset("flat", "Flat", listOf(0f, 0f, 0f, 0f, 0f)),
    EqPreset("bass", "Bass Boost", listOf(0.85f, 0.55f, 0.05f, 0.1f, 0.25f)),
    EqPreset("pop", "Pop", listOf(-0.15f, 0.25f, 0.55f, 0.35f, -0.1f)),
    EqPreset("rock", "Rock", listOf(0.65f, 0.3f, -0.25f, 0.35f, 0.7f)),
    EqPreset("vocal", "Vocal", listOf(-0.25f, -0.05f, 0.65f, 0.5f, 0.1f)),
    EqPreset("jazz", "Jazz", listOf(0.4f, 0.2f, -0.15f, 0.25f, 0.5f))
)

data class EqualizerState(
    val isSupported: Boolean = false,
    val enabled: Boolean = false,
    val activePresetId: String = "flat",
    val minLevelMb: Short = -1500,
    val maxLevelMb: Short = 1500,
    val bands: List<EqBand> = emptyList()
)

/**
 * Manages a real Android hardware/software Equalizer attached to ExoPlayer's audio session.
 */
class EqualizerController(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("as_music_eq", Context.MODE_PRIVATE)
    private var equalizer: Equalizer? = null
    private var attachedSessionId: Int = -1

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    fun attachToSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == attachedSessionId) return
        release()
        attachedSessionId = audioSessionId
        try {
            val eq = Equalizer(0, audioSessionId)
            val savedEnabled = prefs.getBoolean("eq_enabled", false)
            val savedPreset = prefs.getString("eq_preset", "flat") ?: "flat"
            val range = eq.bandLevelRange
            val minMb = range.getOrElse(0) { (-1500).toShort() }
            val maxMb = range.getOrElse(1) { 1500.toShort() }
            val count = eq.numberOfBands.toInt()
            val bands = buildList {
                for (i in 0 until count) {
                    val idx = i.toShort()
                    val savedLevel = prefs.getInt("eq_band_$i", 0).coerceIn(minMb.toInt(), maxMb.toInt()).toShort()
                    eq.setBandLevel(idx, savedLevel)
                    val hz = eq.getCenterFreq(idx) / 1000
                    val label = if (hz >= 1000) "${hz / 1000}k" else "$hz"
                    add(EqBand(index = idx, frequencyLabel = "${label}Hz", levelMb = savedLevel))
                }
            }
            eq.enabled = savedEnabled
            equalizer = eq
            _state.value = EqualizerState(
                isSupported = true,
                enabled = savedEnabled,
                activePresetId = savedPreset,
                minLevelMb = minMb,
                maxLevelMb = maxMb,
                bands = bands
            )
        } catch (e: Exception) {
            Log.w(TAG, "Equalizer unavailable on session=$audioSessionId", e)
            _state.value = EqualizerState(isSupported = false)
        }
    }

    fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("eq_enabled", enabled).apply()
        runCatching { equalizer?.enabled = enabled }
        _state.value = _state.value.copy(enabled = enabled)
    }

    fun setBandLevel(bandIndex: Short, levelMb: Short) {
        val current = _state.value
        val clamped = levelMb.toInt().coerceIn(current.minLevelMb.toInt(), current.maxLevelMb.toInt()).toShort()
        prefs.edit()
            .putInt("eq_band_${bandIndex.toInt()}", clamped.toInt())
            .putString("eq_preset", "custom")
            .apply()
        runCatching { equalizer?.setBandLevel(bandIndex, clamped) }
        _state.value = current.copy(
            activePresetId = "custom",
            bands = current.bands.map { if (it.index == bandIndex) it.copy(levelMb = clamped) else it }
        )
    }

    fun applyPreset(preset: EqPreset) {
        val current = _state.value
        if (!current.isSupported || current.bands.isEmpty()) return
        val editor = prefs.edit().putString("eq_preset", preset.id)
        val updatedBands = current.bands.mapIndexed { idx, band ->
            val norm = preset.normalizedOffsets.getOrElse(idx) { 0f }.coerceIn(-1f, 1f)
            val targetMb = (if (norm >= 0f) norm * current.maxLevelMb else norm * (-current.minLevelMb))
                .toInt()
                .coerceIn(current.minLevelMb.toInt(), current.maxLevelMb.toInt())
                .toShort()
            editor.putInt("eq_band_$idx", targetMb.toInt())
            runCatching { equalizer?.setBandLevel(band.index, targetMb) }
            band.copy(levelMb = targetMb)
        }
        editor.apply()
        _state.value = current.copy(
            enabled = true,
            activePresetId = preset.id,
            bands = updatedBands
        )
        prefs.edit().putBoolean("eq_enabled", true).apply()
        runCatching { equalizer?.enabled = true }
    }

    fun release() {
        runCatching { equalizer?.release() }
        equalizer = null
        attachedSessionId = -1
    }

    companion object {
        private const val TAG = "EqualizerController"
    }
}
