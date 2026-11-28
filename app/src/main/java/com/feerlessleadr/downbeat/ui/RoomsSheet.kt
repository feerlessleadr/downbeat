package com.feerlessleadr.downbeat.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.clip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.painterResource
import com.feerlessleadr.downbeat.R
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.feerlessleadr.downbeat.data.MusicRepository
import com.feerlessleadr.downbeat.data.PlaybackController
import com.feerlessleadr.downbeat.data.RoomLogic
import com.feerlessleadr.downbeat.data.RoomRow
import androidx.compose.foundation.layout.fillMaxSize
import kotlinx.coroutines.launch

/**
 * "Play in": one list of rooms. A tick means the room is part of what plays now. Ticking adds a room to play
 * together, unticking removes it, and tapping a room that cannot join switches to it (docs/design.md).
 * The rows are recomputed from live state, so the sheet follows whatever the server reports after each tap.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomsSheet(
    repo: MusicRepository,
    controller: PlaybackController,
    onError: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Text("Play on", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp))
        Spacer(Modifier.height(8.dp))
        RoomsList(repo, controller, onError)
    }
}

/** The Rooms destination of the bottom bar: the same list as the sheet, as a page with a title and a status card. Works while nothing plays. */
@Composable
fun RoomsPage(repo: MusicRepository, controller: PlaybackController, onError: (String) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text("Rooms", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 24.dp, top = 16.dp, bottom = 12.dp))
        RoomsList(repo, controller, onError, showSummary = true)
    }
}

/**
 * Every room with its power button and volume, grouped into the ones playing here and the others, plus "Turn everything
 * off". The target (leader) is worked out from live state on every pass, because it changes after a tap (a switch).
 * With [showSummary] a card on top says where the music is playing, with the all-off button inside it.
 */
@Composable
fun RoomsList(repo: MusicRepository, controller: PlaybackController, onError: (String) -> Unit, showSummary: Boolean = false) {
    val state by repo.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val selected by repo.selectedRoomId.collectAsStateWithLifecycle()
    val hidden by repo.hiddenRooms.collectAsStateWithLifecycle()
    val leader = RoomLogic.effectiveLeader(state.players, selected, hidden)
    if (leader == null) {
        Text(
            "No rooms are available.", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(24.dp),
        )
        return
    }
    val rows = RoomLogic.rows(state.players, leader, hidden)
    val canPowerOffAll = RoomLogic.powerOffTargets(state.players, hidden).isNotEmpty()
    val here = rows.filter { it.ticked }
    val others = rows.filter { !it.ticked }
    val offAll: () -> Unit = { scope.launch { controller.powerOffAll()?.let(onError) } }
    fun tap(row: RoomRow) { scope.launch { controller.tapRoom(leader, row.player.playerId)?.let(onError) } }
    fun volume(row: RoomRow, level: Int) { scope.launch { controller.setRoomVolume(row.player.playerId, level)?.let(onError) } }
    fun power(row: RoomRow) { scope.launch { controller.setRoomPower(row.player.playerId, !row.powered)?.let(onError) } }
    LazyColumn(Modifier.fillMaxWidth()) {
        if (showSummary) {
            item(key = "summary") {
                Row(
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_speaker), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text("Playing in", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(hereSummary(here), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(onClick = offAll, enabled = canPowerOffAll) { Text("All off") }
                }
            }
        }
        if (here.isNotEmpty()) item(key = "h-here") { RoomsHeading("Playing here") }
        val leaderRow = here.firstOrNull { it.player.playerId == leader.playerId }
        val members = here.filter { it.player.playerId != leader.playerId }
        if (leaderRow != null && members.isNotEmpty()) {
            // Rooms playing together are one card: the group on top, its speakers inside (closed until opened).
            item(key = "group-" + leader.playerId) {
                GroupCard(
                    leader = leaderRow, members = members, isStaticGroup = leader.type == "group",
                    onVolume = { volume(leaderRow, it) }, onPower = { power(leaderRow) },
                    onMemberTap = { tap(it) }, onMemberVolume = { row, level -> volume(row, level) }, onMemberPower = { power(it) },
                )
            }
        } else {
            items(here, key = { "r-" + it.player.playerId }) { row ->
                RoomRowItem(row, onTap = { tap(row) }, onVolume = { volume(row, it) }, onPower = { power(row) })
            }
        }
        if (others.isNotEmpty()) item(key = "h-others") { RoomsHeading(if (here.isEmpty()) "Rooms" else "Other rooms") }
        items(others, key = { "r-" + it.player.playerId }) { row ->
            RoomRowItem(row, onTap = { tap(row) }, onVolume = { volume(row, it) }, onPower = { power(row) })
        }
        if (!showSummary) {
            item(key = "off-all") {
                TextButton(onClick = offAll, enabled = canPowerOffAll, modifier = Modifier.padding(horizontal = 16.dp)) { Text("Turn everything off") }
            }
        }
        item(key = "end") { Spacer(Modifier.height(16.dp)) }
    }
}

private fun hereSummary(here: List<RoomRow>): String = when (here.size) {
    0 -> "No room"
    1 -> here[0].player.name
    else -> "${here[0].player.name} + ${here.size - 1} more"
}

@Composable
private fun RoomsHeading(title: String) {
    Text(
        title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 24.dp, top = 20.dp, bottom = 4.dp),
    )
}

@Composable
private fun RoomRowItem(row: RoomRow, onTap: () -> Unit, onVolume: (Int) -> Unit, onPower: () -> Unit) {
    val room = row.player
    val active = row.ticked
    Column(
        Modifier.fillMaxWidth().clickable(enabled = row.enabled, onClick = onTap).padding(horizontal = 24.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(CircleShape)
                    .background(if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_speaker), contentDescription = null,
                    tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(
                    room.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = if (room.available && row.powered) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    row.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (row.canPower) {
                IconButton(onClick = onPower) {
                    Icon(
                        painterResource(R.drawable.ic_power),
                        contentDescription = if (row.powered) "Turn ${room.name} off" else "Turn ${room.name} on",
                        tint = if (row.powered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        // A volume slider for each room that is part of what plays and can set its own volume (a static group's own slider sets the group).
        if (active && room.available && room.supports("volume_set")) {
            val serverVolume = room.volumeLevel?.toFloat() ?: 0f
            var volume by remember(room.playerId, serverVolume) { mutableFloatStateOf(serverVolume) }
            Slider(
                value = volume,
                onValueChange = { volume = it },
                onValueChangeFinished = { onVolume(volume.toInt()) },
                valueRange = 0f..100f,
                modifier = Modifier.padding(start = 54.dp),
            )
        }
    }
}

/**
 * Rooms playing together as one bordered card. The top is the group (its name, how many speakers, power, and the volume of
 * the whole group); the speakers inside, each with its own small volume slider, show only when the card is opened.
 */
@Composable
private fun GroupCard(
    leader: RoomRow,
    members: List<RoomRow>,
    isStaticGroup: Boolean,
    onVolume: (Int) -> Unit,
    onPower: () -> Unit,
    onMemberTap: (RoomRow) -> Unit,
    onMemberVolume: (RoomRow, Int) -> Unit,
    onMemberPower: (RoomRow) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val room = leader.player
    val count = members.size
    val line = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    Surface(
        shape = RoundedCornerShape(16.dp), border = BorderStroke(0.5.dp, line), color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth(),
    ) {
        Column(Modifier.animateContentSize()) {
            Column(Modifier.background(MaterialTheme.colorScheme.surfaceVariant).clickable { expanded = !expanded }.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_speaker_group), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(room.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            (if (isStaticGroup) "Group" else "Playing together") + " · $count " + (if (count == 1) "speaker" else "speakers"),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (leader.canPower) {
                        IconButton(onClick = onPower) {
                            Icon(
                                painterResource(R.drawable.ic_power),
                                contentDescription = if (leader.powered) "Turn ${room.name} off" else "Turn ${room.name} on",
                                tint = if (leader.powered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Icon(
                        painterResource(R.drawable.ic_expand_more), contentDescription = if (expanded) "Hide the speakers" else "Show the speakers",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.rotate(if (expanded) 180f else 0f),
                    )
                }
                if (room.available && room.supports("volume_set")) {
                    val serverVolume = room.volumeLevel?.toFloat() ?: 0f
                    var volume by remember(room.playerId, serverVolume) { mutableFloatStateOf(serverVolume) }
                    Slider(
                        value = volume, onValueChange = { volume = it }, onValueChangeFinished = { onVolume(volume.toInt()) },
                        valueRange = 0f..100f, modifier = Modifier.padding(start = 54.dp),
                    )
                }
            }
            if (expanded) {
                members.forEach { row ->
                    val member = row.player
                    Row(
                        Modifier.fillMaxWidth().clickable(enabled = row.enabled) { onMemberTap(row) }.padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.padding(start = 6.dp).size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                            Icon(painterResource(R.drawable.ic_speaker), contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Text(
                            member.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(start = 12.dp),
                        )
                        if (member.available && member.supports("volume_set")) {
                            val serverVolume = member.volumeLevel?.toFloat() ?: 0f
                            var volume by remember(member.playerId, serverVolume) { mutableFloatStateOf(serverVolume) }
                            Slider(
                                value = volume, onValueChange = { volume = it }, onValueChangeFinished = { onMemberVolume(row, volume.toInt()) },
                                valueRange = 0f..100f, modifier = Modifier.width(120.dp),
                            )
                        }
                        if (row.canPower) {
                            IconButton(onClick = { onMemberPower(row) }) {
                                Icon(
                                    painterResource(R.drawable.ic_power), contentDescription = if (row.powered) "Turn ${member.name} off" else "Turn ${member.name} on",
                                    tint = if (row.powered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}
