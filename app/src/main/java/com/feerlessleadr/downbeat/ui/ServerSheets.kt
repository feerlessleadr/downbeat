package com.feerlessleadr.downbeat.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feerlessleadr.downbeat.R
import com.feerlessleadr.downbeat.data.taskError
import com.feerlessleadr.downbeat.data.taskSummary
import com.feerlessleadr.downbeat.ma.BackgroundTask
import kotlinx.coroutines.launch

/**
 * One background task as a sheet, like a user or a player: its name and state on top, then a card of what can be done
 * (run now, stop, retry, switch the schedule, read the log). Each action slides the sheet away first, then runs.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskSheet(
    task: BackgroundTask,
    log: String?,
    canSwitchSchedule: Boolean,
    onRun: () -> Unit,
    onStop: () -> Unit,
    onRetry: () -> Unit,
    onScheduleOn: () -> Unit,
    onScheduleOff: () -> Unit,
    onShowLog: () -> Unit,
    onClose: () -> Unit,
) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun closeThen(action: () -> Unit) { scope.launch { state.hide() }.invokeOnCompletion { action() } }
    val line = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    ModalBottomSheet(onDismissRequest = onClose, sheetState = state) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                RoundIcon(R.drawable.ic_refresh, size = 56)
                Spacer(Modifier.height(10.dp))
                Text(task.name.ifBlank { task.id }, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Text(
                    taskSummary(task), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
                )
                taskError(task)?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            Surface(shape = RoundedCornerShape(12.dp), border = BorderStroke(0.5.dp, line), color = MaterialTheme.colorScheme.surface) {
                Column {
                    SheetRow(R.drawable.ic_play, "Run now", "Starts it right away", onClick = { closeThen(onRun) })
                    if (task.allowCancel) {
                        HorizontalDivider(Modifier.padding(start = 54.dp), color = line)
                        SheetRow(R.drawable.ic_stop, "Stop", "Ends the run that is going now", onClick = { closeThen(onStop) })
                    }
                    if (task.allowRetry) {
                        HorizontalDivider(Modifier.padding(start = 54.dp), color = line)
                        SheetRow(R.drawable.ic_refresh, "Retry", "Runs the failed task again", onClick = { closeThen(onRetry) })
                    }
                    if (canSwitchSchedule) {
                        HorizontalDivider(Modifier.padding(start = 54.dp), color = line)
                        SheetRow(R.drawable.ic_power, "Automatic runs on", "It runs on its own schedule", onClick = { closeThen(onScheduleOn) })
                        HorizontalDivider(Modifier.padding(start = 54.dp), color = line)
                        SheetRow(R.drawable.ic_power, "Automatic runs off", "It runs only when you start it", onClick = { closeThen(onScheduleOff) })
                    }
                    HorizontalDivider(Modifier.padding(start = 54.dp), color = line)
                    SheetRow(R.drawable.ic_playlist, "Show its log", "The last lines it wrote", onClick = onShowLog)
                }
            }
            log?.let {
                Spacer(Modifier.height(12.dp))
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    SelectionContainer {
                        Text(
                            it, fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 14.sp,
                            modifier = Modifier.padding(12.dp).heightIn(max = 240.dp).verticalScroll(rememberScrollState()),
                        )
                    }
                }
            }
        }
    }
}
