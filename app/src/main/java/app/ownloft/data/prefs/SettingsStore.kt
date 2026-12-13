package app.ownloft.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ownloft_settings")

/** Definicoes do equalizador. */
data class EqualizerSettings(
    val enabled: Boolean = false,
    /** Predefinicao do sistema (-1 = personalizado). */
    val preset: Int = -1,
    /** Niveis por banda em milibeis. */
    val bandLevels: List<Int> = emptyList(),
)

/** Preferencias locais (DataStore): retoma da reproducao e equalizador. */
class SettingsStore(private val context: Context) {

    private object Keys {
        val queue = stringPreferencesKey("resume_queue")
        val index = intPreferencesKey("resume_index")
        val position = longPreferencesKey("resume_position")
        val shuffle = booleanPreferencesKey("resume_shuffle")
        val repeat = intPreferencesKey("resume_repeat")
        val playlist = longPreferencesKey("resume_playlist")
        val eqEnabled = booleanPreferencesKey("eq_enabled")
        val eqPreset = intPreferencesKey("eq_preset")
        val eqBands = stringPreferencesKey("eq_bands")
    }

    suspend fun saveResume(state: ResumeState) {
        context.dataStore.edit { p ->
            p[Keys.queue] = ResumeState.encodeIds(state.mediaIds)
            p[Keys.index] = state.index
            p[Keys.position] = state.positionMs
            p[Keys.shuffle] = state.shuffle
            p[Keys.repeat] = state.repeatMode
            if (state.playlistId != null) p[Keys.playlist] = state.playlistId else p.remove(Keys.playlist)
        }
    }

    suspend fun loadResume(): ResumeState {
        val p = context.dataStore.data.first()
        val ids = ResumeState.decodeIds(p[Keys.queue])
        if (ids.isEmpty()) return ResumeState.EMPTY
        return ResumeState(
            mediaIds = ids,
            index = (p[Keys.index] ?: 0).coerceIn(0, ids.lastIndex),
            positionMs = (p[Keys.position] ?: 0L).coerceAtLeast(0L),
            shuffle = p[Keys.shuffle] ?: false,
            repeatMode = p[Keys.repeat] ?: 0,
            playlistId = p[Keys.playlist],
        )
    }

    val equalizer: Flow<EqualizerSettings> = context.dataStore.data.map { p ->
        EqualizerSettings(
            enabled = p[Keys.eqEnabled] ?: false,
            preset = p[Keys.eqPreset] ?: -1,
            bandLevels = p[Keys.eqBands].orEmpty().split(',').mapNotNull { it.toIntOrNull() },
        )
    }

    suspend fun saveEqualizer(settings: EqualizerSettings) {
        context.dataStore.edit { p ->
            p[Keys.eqEnabled] = settings.enabled
            p[Keys.eqPreset] = settings.preset
            p[Keys.eqBands] = settings.bandLevels.joinToString(",")
        }
    }
}
