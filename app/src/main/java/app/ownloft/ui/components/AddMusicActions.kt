package app.ownloft.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.ownloft.R
import app.ownloft.ui.OwnloftViewModel

/** Abre os seletores de ficheiros e de pasta do sistema. */
class AddMusicPickers(val pickFiles: () -> Unit, val pickFolder: () -> Unit)

val LocalAddMusic = staticCompositionLocalOf<AddMusicPickers> { error("Seletores nao fornecidos") }

/** Registados na raiz da interface, para o resultado nao se perder quando um painel fecha. */
@Composable
fun rememberAddMusicPickers(vm: OwnloftViewModel): AddMusicPickers {
    val files = rememberLauncherForActivityResult(PickAudioFiles()) { uris -> vm.importFiles(uris) }
    val folder = rememberLauncherForActivityResult(PickAudioFolder()) { uri ->
        if (uri != null) vm.importFolder(uri)
    }
    return remember(files, folder) {
        AddMusicPickers(
            pickFiles = { files.launch(arrayOf("audio/*", "application/ogg")) },
            pickFolder = { folder.launch(Unit) },
        )
    }
}

/**
 * Procurar musicas no armazenamento do telemovel com o seletor de ficheiros do sistema:
 * ficheiros soltos ou uma pasta inteira (com subpastas). Funciona sem a permissao de audio.
 */
@Composable
fun AddMusicActions(vm: OwnloftViewModel, modifier: Modifier = Modifier) {
    val importing by vm.importing.collectAsStateWithLifecycle()
    val pickers = LocalAddMusic.current

    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(stringResource(R.string.import_title), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.import_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = pickers.pickFiles,
                enabled = !importing,
            ) {
                Icon(Icons.Rounded.LibraryMusic, null)
                Text(stringResource(R.string.import_files), modifier = Modifier.padding(start = 6.dp))
            }
            FilledTonalButton(onClick = pickers.pickFolder, enabled = !importing) {
                Icon(Icons.Rounded.FolderOpen, null)
                Text(stringResource(R.string.import_folder), modifier = Modifier.padding(start = 6.dp))
            }
            IconButton(onClick = vm::refreshLibrary) {
                Icon(Icons.Rounded.Refresh, stringResource(R.string.library_refresh))
            }
        }
        if (importing) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.import_working), style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
}
