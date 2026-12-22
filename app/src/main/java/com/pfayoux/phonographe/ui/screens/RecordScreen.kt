package com.pfayoux.phonographe.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HearingDisabled
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pfayoux.phonographe.R
import com.pfayoux.phonographe.recording.Mic
import com.pfayoux.phonographe.recording.MicAlert
import com.pfayoux.phonographe.recording.PauseReason
import com.pfayoux.phonographe.recording.Phase
import com.pfayoux.phonographe.recording.RecorderState
import com.pfayoux.phonographe.recording.SoundLevel
import com.pfayoux.phonographe.recording.formatClock
import com.pfayoux.phonographe.recording.formatPosition
import com.pfayoux.phonographe.ui.components.FillScrollColumn
import com.pfayoux.phonographe.ui.components.MainTopBar
import com.pfayoux.phonographe.ui.components.SecondaryButton
import com.pfayoux.phonographe.ui.components.SoftCard
import com.pfayoux.phonographe.ui.components.micIcon
import com.pfayoux.phonographe.ui.components.micSurface
import com.pfayoux.phonographe.ui.theme.Palette

class RecordActions(
    val onStart: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onPause: () -> Unit = {},
    val onResume: () -> Unit = {},
    val onOpenRecordings: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    val onOpenBluetoothSettings: () -> Unit = {},
    /** Appui long sur le titre : diagnostic du micro (outil de développement). */
    val onOpenDiagnostic: () -> Unit = {},
)

/**
 * Écran d'enregistrement. Ses 6 états (maquette, première rangée) découlent de [state] :
 * prêt, passage aux appareils, en cours, repli téléphone, déconnexion, appareils non connectés.
 * S'y ajoute la pause (à la main ou pendant un appel). Le micro utilisé est toujours affiché.
 */
@Composable
fun RecordScreen(state: RecorderState, actions: RecordActions) {
    val notConnectedIdle = state.phase == Phase.Idle && !state.devicesConnected
    Column(Modifier.fillMaxHeight()) {
        MainTopBar(stringResource(R.string.record_title), onTitleLongPress = actions.onOpenDiagnostic) {
            IconButton(onClick = actions.onOpenRecordings, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = stringResource(R.string.cd_recordings))
            }
            IconButton(onClick = actions.onOpenSettings, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.Tune, contentDescription = stringResource(R.string.cd_settings))
            }
        }
        FillScrollColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
            spacing = 14.dp,
        ) {
            when (val alert = state.alert) {
                null -> DevicesChip(state.devicesConnected)
                else -> AlertCard(alert, onRetry = actions.onRetry)
            }

            if (state.phase == Phase.Activating) ActivatingCard() else MicCard(state.mic)

            if (notConnectedIdle) {
                ConnectHelp(actions.onOpenBluetoothSettings)
            } else {
                LevelMeter(state)
                when (state.phase) {
                    Phase.Recording -> LivePillCentered()
                    Phase.Paused -> PausedPillCentered(state.pauseReason)
                    else -> Unit
                }
                Text(
                    formatClock(state.elapsedSeconds),
                    style = MaterialTheme.typography.displayLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                when (state.phase) {
                    Phase.Idle -> Caption(stringResource(R.string.duration_caption))
                    Phase.Activating -> Caption(stringResource(R.string.activating_caption))
                    Phase.Paused -> if (state.pauseReason == PauseReason.Interruption) {
                        Caption(stringResource(R.string.paused_interruption_caption))
                    }
                    Phase.Recording -> Unit
                }
            }

            when (state.phase) {
                Phase.Idle -> if (notConnectedIdle) {
                    RecordButton(
                        kind = RecordButtonKind.Start,
                        label = stringResource(R.string.action_record_phone),
                        description = stringResource(R.string.cd_start_phone),
                        onClick = actions.onStart,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                } else {
                    RecordButton(RecordButtonKind.Start, stringResource(R.string.action_record), stringResource(R.string.cd_start), actions.onStart)
                }
                Phase.Activating ->
                    RecordButton(RecordButtonKind.Cancel, stringResource(R.string.action_cancel), stringResource(R.string.action_cancel), actions.onCancel)
                Phase.Recording, Phase.Paused -> {
                    RecordButton(RecordButtonKind.Stop, stringResource(R.string.action_stop), stringResource(R.string.cd_stop), actions.onStop)
                    PauseButton(state, actions)
                }
            }
        }
    }
}

@Composable
private fun DevicesChip(connected: Boolean) {
    val (bg, fg, icon, text) = if (connected) {
        ChipStyle(Palette.OkContainer, Palette.Ok, Icons.Rounded.CheckCircleOutline, stringResource(R.string.devices_connected))
    } else {
        ChipStyle(Palette.OffContainer, Palette.TextSecondary, Icons.Rounded.RemoveCircleOutline, stringResource(R.string.devices_not_connected))
    }
    Row(
        Modifier
            .heightIn(min = 40.dp)
            .background(bg, RoundedCornerShape(20.dp))
            .padding(start = 12.dp, end = 16.dp, top = 4.dp, bottom = 4.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = fg)
    }
}

private data class ChipStyle(val bg: Color, val fg: Color, val icon: ImageVector, val text: String)

/** L'indicateur de micro actif : bleu plein pour les appareils, brun pointillé pour le téléphone. */
@Composable
fun MicCard(mic: Mic) {
    val shape = RoundedCornerShape(20.dp)
    val label = stringResource(R.string.mic_label)
    val value = stringResource(if (mic == Mic.HearingAids) R.string.mic_hearing_aids else R.string.mic_phone)
    Row(
        Modifier
            .fillMaxWidth()
            .micSurface(mic, shape, 20.dp)
            .padding(16.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            Modifier.size(56.dp).background(if (mic == Mic.HearingAids) Palette.Primary else Palette.Phone, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(micIcon(mic), contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
        }
        Column {
            Text(label, style = MaterialTheme.typography.bodySmall, color = Palette.TextTertiary)
            Text(value, style = MaterialTheme.typography.headlineSmall)
        }
    }
}

@Composable
private fun ActivatingCard() {
    val shape = RoundedCornerShape(20.dp)
    val description = stringResource(R.string.cd_activating)
    Column(
        Modifier
            .fillMaxWidth()
            .background(Palette.SurfaceSoft, shape)
            .border(2.dp, Palette.Primary, shape)
            .padding(16.dp),
    ) {
        Row(
            Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.size(56.dp).background(Palette.Primary, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Autorenew, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Column {
                Text(stringResource(R.string.mic_activating_label), style = MaterialTheme.typography.bodySmall, color = Palette.TextTertiary)
                Text(stringResource(R.string.mic_activating), style = MaterialTheme.typography.headlineSmall)
            }
        }
        LinearProgressIndicator(
            modifier = Modifier
                .padding(top = 10.dp)
                .fillMaxWidth()
                .height(8.dp)
                .semantics { contentDescription = description },
            color = Palette.Primary,
            trackColor = Palette.ProgressTrack,
            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }
}

@Composable
private fun LevelMeter(state: RecorderState) {
    val levelText = stringResource(
        when (state.level) {
            SoundLevel.Calm -> R.string.level_calm
            SoundLevel.Waiting -> R.string.level_waiting
            SoundLevel.Good -> R.string.level_good
            SoundLevel.Weak -> R.string.level_weak
        },
    )
    val barColor = when {
        state.phase != Phase.Recording -> Palette.IdleBar
        state.mic == Mic.HearingAids -> Palette.Primary
        else -> Palette.Phone
    }
    val label = stringResource(R.string.sound_received)
    Column(
        Modifier
            .fillMaxWidth()
            .background(Palette.SurfaceSoft, RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .clearAndSetSemantics { contentDescription = "$label : $levelText" },
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = Palette.TextSecondary)
            Text(levelText, style = MaterialTheme.typography.labelMedium)
        }
        Row(
            Modifier.padding(top = 6.dp).fillMaxWidth().height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            state.levels.forEach { level ->
                val height = if (state.phase == Phase.Recording) 56.dp * level else 56.dp * level / 7
                Box(
                    Modifier
                        .weight(1f)
                        .height(maxOf(height, 4.dp))
                        .background(barColor, RoundedCornerShape(3.dp)),
                )
            }
        }
    }
}

@Composable
private fun LivePillCentered() {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        com.pfayoux.phonographe.ui.components.LivePill(stringResource(R.string.recording_live))
    }
}

@Composable
private fun PausedPillCentered(reason: PauseReason?) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .heightIn(min = 36.dp)
                .background(Palette.OffContainer, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.Pause, contentDescription = null, tint = Palette.Ink, modifier = Modifier.size(18.dp))
            Text(
                stringResource(if (reason == PauseReason.Interruption) R.string.recording_paused_interruption else R.string.recording_paused),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

/** Pause / Reprendre, sous le gros bouton Arrêter. Absent pendant une interruption : la reprise est automatique. */
@Composable
private fun PauseButton(state: RecorderState, actions: RecordActions) {
    if (state.pauseReason == PauseReason.Interruption) return
    val paused = state.phase == Phase.Paused
    val description = stringResource(if (paused) R.string.cd_resume else R.string.cd_pause)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        SecondaryButton(
            text = stringResource(if (paused) R.string.action_resume else R.string.action_pause),
            onClick = if (paused) actions.onResume else actions.onPause,
            icon = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
            modifier = Modifier.semantics { contentDescription = description },
        )
    }
}

@Composable
private fun Caption(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = Palette.TextTertiary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(bottom = 0.dp),
    )
}

enum class RecordButtonKind { Start, Stop, Cancel }

/** Gros bouton rond rouge, avec son halo et son libellé en dessous. */
@Composable
fun RecordButton(
    kind: RecordButtonKind,
    label: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val soft = kind == RecordButtonKind.Cancel
        Box(Modifier.size(128.dp).background(Palette.RecordHalo, CircleShape), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Surface(
                onClick = onClick,
                shape = CircleShape,
                color = if (soft) Palette.RecordContainer else Palette.Record,
                contentColor = if (soft) Palette.OnRecordContainer else Color.White,
                border = if (soft) androidx.compose.foundation.BorderStroke(3.dp, Palette.Record) else null,
                modifier = Modifier.size(112.dp).semantics { contentDescription = description },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    when (kind) {
                        RecordButtonKind.Start -> Box(Modifier.size(40.dp).background(Color.White, CircleShape))
                        RecordButtonKind.Stop -> Box(Modifier.size(36.dp).background(Color.White, RoundedCornerShape(6.dp)))
                        RecordButtonKind.Cancel -> Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(48.dp))
                    }
                }
            }
        }
        Text(
            label,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.clearAndSetSemantics { },
        )
    }
}

/** Interrupteur aux couleurs des maquettes. */
@Composable
fun AppSwitch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedTrackColor = Palette.Primary,
            checkedThumbColor = Color.White,
            checkedBorderColor = Palette.Primary,
            uncheckedTrackColor = Palette.TrackOff,
            uncheckedThumbColor = Palette.Outline,
            uncheckedBorderColor = Palette.Outline,
        ),
    )
}

/** Alerte jaune : changement de micro imposé, avec le nombre de vibrations qui l'ont signalé. */
@Composable
private fun AlertCard(alert: MicAlert, onRetry: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val (icon, title, body) = when (alert) {
        MicAlert.SwitchFailed -> Triple(
            Icons.Rounded.WarningAmber,
            stringResource(R.string.alert_fallback_title),
            stringResource(R.string.alert_fallback_body),
        )
        is MicAlert.Disconnected -> Triple(
            Icons.Rounded.HearingDisabled,
            stringResource(R.string.alert_disconnected_title, formatPosition(alert.atSeconds)),
            stringResource(R.string.alert_disconnected_body),
        )
    }
    Row(
        Modifier
            .fillMaxWidth()
            .background(Palette.WarnContainer, shape)
            .border(2.dp, Palette.Warn, shape)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Palette.OnWarn, modifier = Modifier.size(26.dp))
        Column(Modifier.weight(1f)) {
            Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Assertive }) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = Palette.OnWarn, modifier = Modifier.padding(bottom = 4.dp))
                Text(body, style = MaterialTheme.typography.bodySmall, color = Palette.OnWarn)
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp).heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Vibration, contentDescription = null, tint = Palette.OnWarn, modifier = Modifier.size(18.dp))
                    Text(
                        stringResource(R.string.alert_vibrations, alert.vibrations),
                        style = MaterialTheme.typography.labelSmall,
                        color = Palette.OnWarn,
                    )
                }
                if (alert == MicAlert.SwitchFailed) {
                    TextButton(onClick = onRetry, contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Text(
                            stringResource(R.string.action_retry),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Palette.PrimaryText,
                            textDecoration = TextDecoration.Underline,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectHelp(onOpenBluetoothSettings: () -> Unit) {
    SoftCard(spacing = 0.dp) {
        Text(stringResource(R.string.help_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(bottom = 8.dp))
        listOf(R.string.help_step_1, R.string.help_step_2, R.string.help_step_3).forEachIndexed { index, step ->
            Row(Modifier.padding(start = 4.dp)) {
                Text("${index + 1}.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(18.dp))
                Text(stringResource(step), style = MaterialTheme.typography.bodyMedium)
            }
        }
        SecondaryButton(
            text = stringResource(R.string.action_bluetooth_settings),
            onClick = onOpenBluetoothSettings,
            icon = Icons.Rounded.Bluetooth,
            minHeight = 52.dp,
            textSize = 17,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
        )
    }
}
