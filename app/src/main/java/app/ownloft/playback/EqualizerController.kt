package app.ownloft.playback

import android.media.audiofx.Equalizer
import app.ownloft.data.prefs.EqualizerSettings
import app.ownloft.data.prefs.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EqualizerBand(val index: Int, val centerHz: Int)

data class EqualizerInfo(
    val available: Boolean = false,
    val bands: List<EqualizerBand> = emptyList(),
    val minLevel: Int = -1500,
    val maxLevel: Int = 1500,
    val presets: List<String> = emptyList(),
)

/** Equalizador do sistema (android.media.audiofx) ligado a sessao de audio do leitor. */
class EqualizerController(
    private val store: SettingsStore,
    private val scope: CoroutineScope,
) {
    private var equalizer: Equalizer? = null

    private val _info = MutableStateFlow(EqualizerInfo())
    val info: StateFlow<EqualizerInfo> = _info.asStateFlow()

    val settings: StateFlow<EqualizerSettings> =
        store.equalizer.stateIn(scope, SharingStarted.Eagerly, EqualizerSettings())

    init {
        scope.launch { settings.collect { apply(it) } }
    }

    fun attach(audioSessionId: Int) {
        release()
        if (audioSessionId <= 0) return
        val eq = runCatching { Equalizer(0, audioSessionId) }.getOrNull() ?: return
        equalizer = eq
        runCatching {
            val range = eq.bandLevelRange
            _info.value = EqualizerInfo(
                available = true,
                bands = (0 until eq.numberOfBands).map { EqualizerBand(it, eq.getCenterFreq(it.toShort()) / 1000) },
                minLevel = range[0].toInt(),
                maxLevel = range[1].toInt(),
                presets = (0 until eq.numberOfPresets).map { eq.getPresetName(it.toShort()) },
            )
        }
        apply(settings.value)
    }

    fun release() {
        equalizer?.release()
        equalizer = null
    }

    fun setEnabled(enabled: Boolean) = save(settings.value.copy(enabled = enabled))

    fun usePreset(preset: Int) {
        val eq = equalizer
        val levels = if (eq != null) {
            runCatching {
                eq.usePreset(preset.toShort())
                (0 until eq.numberOfBands).map { eq.getBandLevel(it.toShort()).toInt() }
            }.getOrDefault(settings.value.bandLevels)
        } else {
            settings.value.bandLevels
        }
        save(settings.value.copy(preset = preset, bandLevels = levels))
    }

    fun setBandLevel(band: Int, level: Int) {
        val count = _info.value.bands.size
        val levels = settings.value.bandLevels.toMutableList()
        while (levels.size < count) levels += 0
        if (band in levels.indices) levels[band] = level
        save(settings.value.copy(preset = -1, bandLevels = levels))
    }

    fun reset() = save(EqualizerSettings(enabled = settings.value.enabled, preset = -1, bandLevels = List(_info.value.bands.size) { 0 }))

    private fun save(s: EqualizerSettings) {
        scope.launch { store.saveEqualizer(s) }
    }

    private fun apply(s: EqualizerSettings) {
        val eq = equalizer ?: return
        runCatching {
            if (s.preset >= 0 && s.preset < eq.numberOfPresets) {
                eq.usePreset(s.preset.toShort())
            } else {
                s.bandLevels.forEachIndexed { i, level ->
                    if (i < eq.numberOfBands) eq.setBandLevel(i.toShort(), level.toShort())
                }
            }
            eq.enabled = s.enabled
        }
    }
}
