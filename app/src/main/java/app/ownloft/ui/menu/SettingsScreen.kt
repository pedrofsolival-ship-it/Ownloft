package app.ownloft.ui.menu

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.ownloft.R
import app.ownloft.ui.AppLinks
import app.ownloft.ui.components.UpdateAppDialog

/** Definicoes: atualizar a app, equalizador, privacidade. */
@Composable
fun SettingsScreen(padding: PaddingValues, onOpenEqualizer: () -> Unit, onMessage: (String) -> Unit) {
    val context = LocalContext.current
    var showUpdate by rememberSaveable { mutableStateOf(false) }
    val noBrowser = stringResource(R.string.update_no_browser)
    val version = appVersionName(context)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)) {
        ListItem(
            modifier = Modifier.clickable { showUpdate = true },
            leadingContent = { Icon(Icons.Rounded.SystemUpdate, null, tint = MaterialTheme.colorScheme.primary) },
            headlineContent = { Text(stringResource(R.string.update_app)) },
            supportingContent = { Text(stringResource(R.string.update_installed_version, version)) },
        )
        ListItem(
            modifier = Modifier.clickable(onClick = onOpenEqualizer),
            leadingContent = { Icon(Icons.Rounded.Equalizer, null, tint = MaterialTheme.colorScheme.primary) },
            headlineContent = { Text(stringResource(R.string.equalizer)) },
        )
        ListItem(
            leadingContent = { Icon(Icons.Rounded.Lock, null, tint = MaterialTheme.colorScheme.primary) },
            headlineContent = { Text(stringResource(R.string.privacy_title)) },
            supportingContent = { Text(stringResource(R.string.privacy_text)) },
        )
    }

    if (showUpdate) {
        UpdateAppDialog(
            versionName = version,
            onDismiss = { showUpdate = false },
            onOpen = {
                showUpdate = false
                val opened = runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(AppLinks.PROJECT_PAGE)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }.isSuccess
                if (!opened) onMessage(noBrowser)
            },
        )
    }
}

@Suppress("DEPRECATION")
private fun appVersionName(context: Context): String = runCatching {
    val pm = context.packageManager
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
    } else {
        pm.getPackageInfo(context.packageName, 0)
    }
    info.versionName
}.getOrNull() ?: "?"
