package com.feerlessleadr.downbeat.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.feerlessleadr.downbeat.R
import com.feerlessleadr.downbeat.ma.PlayerConfig

/**
 * One player, as the same kind of sheet as a user: its name and small pills (the kind of player, on or off), a grouped card
 * (Player on switch, Settings), and Forget set apart with its confirmation on a page inside the sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSheet(
    player: PlayerConfig,
    onTurnOn: () -> Unit,
    onTurnOff: () -> Unit,
    onSettings: () -> Unit,
    onForget: () -> Unit,
    onClose: () -> Unit,
) {
    var confirmForget by remember { mutableStateOf(false) }
    val line = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetScope = rememberCoroutineScope()
    fun closeThen(action: () -> Unit) { sheetScope.launch { sheetState.hide() }.invokeOnCompletion { action() } }
    ModalBottomSheet(onDismissRequest = onClose, sheetState = sheetState) {
        BackHandler(enabled = confirmForget) { confirmForget = false }
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Icon(
                        painterResource(R.drawable.ic_speaker), contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(30.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(player.displayName, style = MaterialTheme.typography.titleLarge)
                if (player.defaultName != null && player.displayName != player.defaultName) {
                    Text(player.defaultName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (player.provider.isNotBlank()) {
                        Pill(player.provider.replace('_', ' ').replaceFirstChar { it.uppercase() }, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (player.enabled) {
                        Pill("On", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                    } else {
                        Pill("Turned off", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            AnimatedContent(
                targetState = confirmForget,
                transitionSpec = { (fadeIn(tween(220, delayMillis = 90)) togetherWith fadeOut(tween(90))).using(SizeTransform(clip = false)) },
                label = "playerPage",
            ) { confirming -> Column { if (confirming) {
                PageTop("Forget this player?", onBack = { confirmForget = false })
                Text(
                    "Music Assistant drops its saved settings for ${player.displayName}. A player that is still on the network may show up again by itself. Nothing is deleted from your music.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { closeThen(onForget) }, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError),
                ) { Text("Forget ${player.displayName}") }
            } else {
                Surface(shape = RoundedCornerShape(12.dp), border = BorderStroke(0.5.dp, line), color = MaterialTheme.colorScheme.surface) {
                    Column {
                        SheetRow(
                            icon = R.drawable.ic_power, title = "Player on",
                            subtitle = if (player.enabled) "Shows up in the room list" else "Turned off: hidden everywhere",
                            onClick = { closeThen { if (player.enabled) onTurnOff() else onTurnOn() } },
                            trailing = { Switch(checked = player.enabled, onCheckedChange = { on -> closeThen { if (on) onTurnOn() else onTurnOff() } }) },
                        )
                        HorizontalDivider(Modifier.padding(start = 54.dp), color = line)
                        SheetRow(
                            icon = R.drawable.ic_shield, title = "Settings", subtitle = "Name, volume limits and the rest of its options",
                            onClick = { closeThen(onSettings) }, trailing = { Chevron() },
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Surface(shape = RoundedCornerShape(12.dp), border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)), color = MaterialTheme.colorScheme.surface) {
                    SheetRow(
                        icon = R.drawable.ic_delete, title = "Forget this player", subtitle = "Asks you to confirm first",
                        onClick = { confirmForget = true }, titleColor = MaterialTheme.colorScheme.error, iconTint = MaterialTheme.colorScheme.error,
                    )
                }
            }
            }
            }
        }
    }
}
