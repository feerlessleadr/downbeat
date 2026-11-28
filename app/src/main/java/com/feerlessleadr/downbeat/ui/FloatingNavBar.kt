package com.feerlessleadr.downbeat.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

/** How the bottom bar shows tab names (stored in the preferences, so never rename a value). */
object TabLabels {
    const val SELECTED = "selected"
    const val ALL = "all"
    const val NONE = "none"
    val CHOICES = listOf(SELECTED to "Selected", ALL to "All", NONE to "None")

    fun sanitize(value: String?): String = if (value == ALL || value == NONE) value else SELECTED
}

/**
 * The bottom bar as a floating rounded bar with space around it. The current tab sits in a pill; [labels] decides whether
 * names show for the current tab only (the pill widens to hold it), for every tab, or for none (icons only; the names are
 * still read out for accessibility).
 */
@Composable
fun FloatingNavBar(
    items: List<Destination>,
    selectedId: String,
    labels: String,
    onSelect: (Destination) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(30.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEach { dest ->
                val selected = dest.id == selectedId
                NavBarItem(dest, selected, labels, onClick = { onSelect(dest) })
            }
        }
    }
}

@Composable
private fun NavBarItem(dest: Destination, selected: Boolean, labels: String, onClick: () -> Unit) {
    val container by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent, label = "navPill",
    )
    val content = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    val showLabel = when (labels) {
        TabLabels.ALL -> true
        TabLabels.NONE -> false
        else -> selected
    }
    val stacked = labels == TabLabels.ALL
    Box(
        Modifier.clip(RoundedCornerShape(24.dp)).background(container)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (stacked) {
            Column(
                Modifier.padding(horizontal = 14.dp, vertical = 6.dp).heightIn(min = 40.dp).animateContentSize(),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Icon(painterResource(dest.icon), contentDescription = if (showLabel) null else dest.label, tint = content, modifier = Modifier.size(24.dp))
                Text(dest.label, style = MaterialTheme.typography.labelSmall, color = content, maxLines = 1)
            }
        } else {
            Row(
                Modifier.padding(horizontal = 14.dp, vertical = 8.dp).heightIn(min = 40.dp).animateContentSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(dest.icon), contentDescription = if (showLabel) null else dest.label, tint = content, modifier = Modifier.size(24.dp))
                if (showLabel) {
                    Text(dest.label, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}
