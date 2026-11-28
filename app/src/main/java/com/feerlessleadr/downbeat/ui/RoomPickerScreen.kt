package com.feerlessleadr.downbeat.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.feerlessleadr.downbeat.R
import com.feerlessleadr.downbeat.data.MusicRepository
import com.feerlessleadr.downbeat.data.RoomLogic
import com.feerlessleadr.downbeat.data.visibleRooms
import com.feerlessleadr.downbeat.ma.Player

/**
 * "Which rooms do you want to see?" Shown once after the first connection and again from Settings.
 * The first time, TVs and receivers (players that only have volume controls) start unticked. Speakers and groups are in
 * one card, TVs and receivers in another.
 */
@Composable
fun RoomPickerScreen(repo: MusicRepository, firstRun: Boolean, onDone: () -> Unit) {
    val state by repo.state.collectAsStateWithLifecycle()
    val hidden by repo.hiddenRooms.collectAsStateWithLifecycle()
    val rooms = visibleRooms(state.players)
    // Start from the saved choice, or from the suggestion the first time. Rooms new to the server start ticked.
    var unticked by remember {
        mutableStateOf(if (firstRun) RoomLogic.suggestedHidden(state.players) else hidden)
    }
    val tickedCount = rooms.count { it.playerId !in unticked }
    val (volumeOnly, speakers) = rooms.partition { it.type != "group" && !it.supports("pause") }

    @Composable
    fun roomCard(list: List<Player>) {
        SectionCard {
            list.forEachIndexed { index, room ->
                val ticked = room.playerId !in unticked
                if (index > 0) CardDivider()
                CardRow(
                    title = room.name,
                    subtitle = when {
                        room.type == "group" -> "Group"
                        !room.supports("pause") -> "Volume only (TV or receiver)"
                        else -> "Speaker"
                    },
                    muted = !ticked,
                    onClick = { unticked = if (ticked) unticked + room.playerId else unticked - room.playerId },
                    leading = { RoundIcon(if (room.type == "group") R.drawable.ic_speaker_group else R.drawable.ic_speaker, active = ticked) },
                    trailing = { TickCircle(ticked) },
                )
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = if (firstRun) "Choose your rooms" else "Rooms to show",
            subtitle = if (firstRun) "Untick anything you won't play music in, such as TVs. You can change this later in Settings."
            else "$tickedCount of ${rooms.size} shown. Untick the rooms you don't want to see.",
            icon = R.drawable.ic_speaker,
        )
        LazyColumn(Modifier.weight(1f)) {
            if (speakers.isNotEmpty()) {
                item { SectionHeading("Speakers and groups") }
                item { roomCard(speakers) }
            }
            if (volumeOnly.isNotEmpty()) {
                item { SectionHeading("TVs and receivers") }
                item { roomCard(volumeOnly) }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!firstRun) TextButton(onClick = onDone) { Text("Cancel") }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    repo.setHiddenRooms(rooms.map { it.playerId }.filter { it in unticked }.toSet() + (hidden - rooms.map { it.playerId }.toSet()))
                    onDone()
                },
                enabled = tickedCount > 0,
                modifier = Modifier.height(48.dp),
            ) { Text("Done") }
        }
    }
}
