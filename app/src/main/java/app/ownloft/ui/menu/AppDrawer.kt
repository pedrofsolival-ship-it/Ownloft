package app.ownloft.ui.menu

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.ownloft.R
import app.ownloft.ui.nav.Routes

/** Menu lateral: o que se usa menos vezes. */
@Composable
fun AppDrawer(onNavigate: (String) -> Unit, onRefreshLibrary: () -> Unit) {
    ModalDrawerSheet(drawerContainerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painterResource(R.drawable.ic_logo),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(width = 48.dp, height = 54.dp),
                )
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
            HorizontalDivider(Modifier.padding(bottom = 8.dp))
            DrawerEntry(Icons.Rounded.BarChart, R.string.stats) { onNavigate(Routes.STATS) }
            DrawerEntry(Icons.Rounded.History, R.string.recent) { onNavigate(Routes.RECENT) }
            DrawerEntry(Icons.Rounded.Favorite, R.string.favorite_songs) { onNavigate(Routes.FAVORITES) }
            DrawerEntry(Icons.Rounded.Equalizer, R.string.equalizer) { onNavigate(Routes.EQUALIZER) }
            DrawerEntry(Icons.Rounded.Refresh, R.string.library_refresh, onRefreshLibrary)
            DrawerEntry(Icons.Rounded.Settings, R.string.settings) { onNavigate(Routes.SETTINGS) }
        }
    }
}

@Composable
private fun DrawerEntry(icon: ImageVector, label: Int, onClick: () -> Unit) {
    NavigationDrawerItem(
        icon = { Icon(icon, null) },
        label = { Text(stringResource(label)) },
        selected = false,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = Color.Transparent),
        modifier = Modifier.padding(horizontal = 12.dp),
    )
}
