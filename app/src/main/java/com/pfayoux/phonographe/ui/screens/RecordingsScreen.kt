package com.pfayoux.phonographe.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pfayoux.phonographe.R
import com.pfayoux.phonographe.recording.Mic
import com.pfayoux.phonographe.recording.MicHistory
import com.pfayoux.phonographe.recording.ReadableDuration
import com.pfayoux.phonographe.recording.Recording
import com.pfayoux.phonographe.recording.RecordingDay
import com.pfayoux.phonographe.recording.readableDuration
import com.pfayoux.phonographe.recording.recordingDay
import com.pfayoux.phonographe.recording.recordingTime
import com.pfayoux.phonographe.ui.components.BackTopBar
import com.pfayoux.phonographe.ui.components.MicChip
import com.pfayoux.phonographe.ui.components.SoftCard
import com.pfayoux.phonographe.ui.theme.Palette
import java.time.LocalDate

/** Mes enregistrements, du plus récent au plus ancien. */
@Composable
fun RecordingsScreen(
    recordings: List<Recording>,
    today: LocalDate,
    onBack: () -> Unit,
    onListen: (Recording) -> Unit,
    onShare: (Recording) -> Unit,
    onDelete: (Recording) -> Unit,
) {
    Column(Modifier.fillMaxHeight()) {
        BackTopBar(stringResource(R.string.recordings_title), onBack)
        if (recordings.isEmpty()) {
            Text(
                stringResource(R.string.recordings_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = Palette.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 48.dp),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(recordings, key = { it.id }) { recording ->
                    RecordingItem(recording, today, onListen, onShare, onDelete)
                }
            }
        }
    }
}

@Composable
private fun RecordingItem(
    recording: Recording,
    today: LocalDate,
    onListen: (Recording) -> Unit,
    onShare: (Recording) -> Unit,
    onDelete: (Recording) -> Unit,
) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    if (confirmDelete) {
        DeleteDialog(
            label = dateLabel(recording, today),
            onConfirm = {
                confirmDelete = false
                onDelete(recording)
            },
            onDismiss = { confirmDelete = false },
        )
    }
    SoftCard(spacing = 8.dp) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            Text(dateLabel(recording, today), style = MaterialTheme.typography.titleSmall.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize * 19 / 18), modifier = Modifier.weight(1f))
            Text(
                durationLabel(recording.durationSeconds),
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                color = Palette.TextSecondary,
            )
        }
        MicHistoryChip(recording.micHistory)
        Row(Modifier.fillMaxWidth().padding(start = 0.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ItemAction(Icons.Rounded.PlayArrow, stringResource(R.string.action_listen), Palette.PrimaryText) { onListen(recording) }
            ItemAction(Icons.Rounded.Share, stringResource(R.string.action_share), Palette.PrimaryText) { onShare(recording) }
            ItemAction(Icons.Outlined.Delete, stringResource(R.string.action_delete), Palette.OnRecordContainer) { confirmDelete = true }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.ItemAction(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp),
        contentPadding = PaddingValues(4.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = color)
        }
    }
}

/** Les micros par lesquels est passé un enregistrement. */
@Composable
fun MicHistoryChip(history: MicHistory?) {
    when (history) {
        MicHistory.HearingAids -> MicChip(Mic.HearingAids, stringResource(R.string.history_hearing_aids))
        MicHistory.AidsThenPhone -> MicChip(Mic.Phone, stringResource(R.string.history_aids_then_phone))
        MicHistory.Phone -> MicChip(Mic.Phone, stringResource(R.string.history_phone))
        null -> Unit
    }
}

/** Confirmation avant d'effacer un fichier : le dossier est public, il n'y a pas de corbeille. */
@Composable
fun DeleteDialog(label: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = Palette.OnRecordContainer) },
        title = { Text(stringResource(R.string.delete_title), style = MaterialTheme.typography.titleLarge) },
        text = { Text(stringResource(R.string.delete_body, label), style = MaterialTheme.typography.bodyLarge) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.action_confirm), style = MaterialTheme.typography.labelLarge, color = Palette.OnRecordContainer)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), style = MaterialTheme.typography.labelLarge, color = Palette.PrimaryText)
            }
        },
        containerColor = Palette.Paper,
    )
}

@Composable
fun dateLabel(recording: Recording, today: LocalDate): String {
    val time = recordingTime(recording.startedAt)
    return when (val day = recordingDay(recording.startedAt, today)) {
        RecordingDay.Today -> stringResource(R.string.date_today, time)
        RecordingDay.Yesterday -> stringResource(R.string.date_yesterday, time)
        is RecordingDay.Other -> stringResource(R.string.date_other, day.label, time)
    }
}

@Composable
fun durationLabel(seconds: Long): String = when (val d = readableDuration(seconds)) {
    is ReadableDuration.Seconds -> stringResource(R.string.duration_seconds, d.s)
    is ReadableDuration.Minutes -> stringResource(R.string.duration_minutes, d.min, d.s)
    is ReadableDuration.Hours -> stringResource(R.string.duration_hours, d.h, d.min)
}
