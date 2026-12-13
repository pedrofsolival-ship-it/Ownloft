package app.ownloft.ui.player

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.ownloft.R
import app.ownloft.playback.EqualizerController
import java.util.Locale

/** Equalizador do sistema: ligar/desligar, predefinicoes e ajuste por banda. */
@Composable
fun EqualizerScreen(equalizer: EqualizerController, contentPadding: PaddingValues) {
    val info by equalizer.info.collectAsStateWithLifecycle()
    val settings by equalizer.settings.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(16.dp),
    ) {
        if (!info.available) {
            Text(stringResource(R.string.equalizer_unavailable), color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@Column
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.equalizer_enabled), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Switch(checked = settings.enabled, onCheckedChange = equalizer::setEnabled)
        }
        Spacer(Modifier.height(16.dp))

        if (info.presets.isNotEmpty()) {
            Text(stringResource(R.string.equalizer_presets), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            LazyRow {
                itemsIndexed(info.presets) { index, name ->
                    FilterChip(
                        selected = settings.preset == index,
                        onClick = { equalizer.usePreset(index) },
                        label = { Text(name) },
                        enabled = settings.enabled,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }

        info.bands.forEach { band ->
            val level = settings.bandLevels.getOrNull(band.index) ?: 0
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(formatHz(band.centerHz), style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(64.dp))
                Slider(
                    value = level.toFloat(),
                    onValueChange = { equalizer.setBandLevel(band.index, it.toInt()) },
                    valueRange = info.minLevel.toFloat()..info.maxLevel.toFloat(),
                    enabled = settings.enabled,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    String.format(Locale.ROOT, "%+.1f dB", level / 100f),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.width(64.dp).padding(start = 8.dp),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        OutlinedButton(onClick = equalizer::reset, enabled = settings.enabled) {
            Text(stringResource(R.string.equalizer_reset))
        }
    }
}

private fun formatHz(hz: Int): String =
    if (hz >= 1000) String.format(Locale.ROOT, "%.1f kHz", hz / 1000f) else "$hz Hz"
