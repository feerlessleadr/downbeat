package com.feerlessleadr.downbeat.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.feerlessleadr.downbeat.BuildConfig
import com.feerlessleadr.downbeat.R


/**
 * The Settings destination, always the last button on the bottom bar: who this phone is connected to, then the things that
 * change how the app looks and listens, then (administrators only) Music Assistant itself, then this phone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    actions: AppMenuActions,
    serverUrl: String?,
    mediaControls: Boolean,
    onMediaControls: (Boolean) -> Unit,
    /** Shown only for administrator accounts (see MusicRepository.providerAdmin). */
    showProviders: Boolean,
    tabLabels: String,
    onTabLabels: (String) -> Unit,
) {
    var confirmSignOut by remember { mutableStateOf(false) }
    if (confirmSignOut) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text("Sign out?") },
            text = {
                Text("This phone will forget your server and its sign-in, and its access on the server is removed. You will need your username and password to sign in again.")
            },
            confirmButton = { TextButton(onClick = { confirmSignOut = false; actions.onSignOut() }) { Text("Sign out") } },
            dismissButton = { TextButton(onClick = { confirmSignOut = false }) { Text("Cancel") } },
        )
    }
    val host = serverUrl?.toHttpUrlOrNull()?.host ?: serverUrl
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("Settings", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 24.dp, top = 16.dp, bottom = 12.dp))

        // Who this phone is connected to.
        if (host != null) {
            Row(
                Modifier.padding(horizontal = 24.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_server), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Column(Modifier.padding(start = 14.dp)) {
                    Text("Connected to", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(host, style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        SettingsHeading("Listening")
        SettingsRow("Appearance", "Light or dark, and the colours", R.drawable.ic_palette, actions.onAppearance)
        HorizontalDivider()
        SettingsRow("Bottom bar", "Choose the buttons and their order", R.drawable.ic_nav_library, actions.onCustomizeBar)
        HorizontalDivider()
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp)) {
            Text("Bottom bar names", style = MaterialTheme.typography.titleMedium)
            Text(
                "Show the name of the current button only, of every button, or of none",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                TabLabels.CHOICES.forEachIndexed { index, (value, label) ->
                    SegmentedButton(
                        selected = tabLabels == value,
                        onClick = { onTabLabels(value) },
                        shape = SegmentedButtonDefaults.itemShape(index, TabLabels.CHOICES.size),
                        label = { Text(label) },
                    )
                }
            }
        }
        HorizontalDivider()
        SettingsRow("Library tabs", "Choose which kinds of music the Library shows", R.drawable.ic_album, actions.onLibraryTabs)
        HorizontalDivider()
        SettingsRow("Rooms", "Choose which rooms are shown", R.drawable.ic_speaker, actions.onChooseRooms)
        HorizontalDivider()
        Row(
            Modifier.fillMaxWidth().clickable { onMediaControls(!mediaControls) }.padding(horizontal = 24.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_play), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Text("Lock screen controls", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Show what is playing, with play, pause and skip buttons, on the lock screen and in the notification shade",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = mediaControls, onCheckedChange = onMediaControls, modifier = Modifier.padding(start = 12.dp))
        }
        HorizontalDivider()

        if (showProviders) {
            SettingsHeading("Music Assistant")
            SettingsRow("Music sources and players", "See what is connected to Music Assistant, and change its settings", R.drawable.ic_radio, actions.onProviders)
            HorizontalDivider()
            SettingsRow("Server", "Version, users, players, access tokens, background tasks and the log", R.drawable.ic_server, actions.onServer)
            HorizontalDivider()
        }

        SettingsHeading("This phone")
        SettingsRow("Sign out", "Forget this phone and remove its access on the server", R.drawable.ic_logout) { confirmSignOut = true }
        HorizontalDivider()

        Row(Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_info), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Text(
                "Downbeat ${BuildConfig.VERSION_NAME}, built " +
                    java.time.format.DateTimeFormatter.ofPattern("MMM d, h:mm a")
                        .format(java.time.Instant.ofEpochMilli(BuildConfig.BUILD_TIME).atZone(java.time.ZoneId.systemDefault())),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 10.dp),
            )
        }
    }
}

@Composable
private fun SettingsHeading(title: String) {
    Text(
        title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 24.dp, top = 20.dp, bottom = 4.dp),
    )
}

@Composable
private fun SettingsRow(title: String, subtitle: String, icon: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(1f).padding(start = 16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
