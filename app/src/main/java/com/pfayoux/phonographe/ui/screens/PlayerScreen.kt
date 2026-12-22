package com.pfayoux.phonographe.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.pfayoux.phonographe.R
import com.pfayoux.phonographe.recording.Recording
import com.pfayoux.phonographe.recording.formatPosition
import com.pfayoux.phonographe.ui.components.BackTopBar
import com.pfayoux.phonographe.ui.components.FillScrollColumn
import com.pfayoux.phonographe.ui.theme.Palette
import java.time.LocalDate

/** Où en est la réécoute d'un enregistrement. */
data class PlaybackState(
    val positionMillis: Long = 0,
    val durationMillis: Long,
    val playing: Boolean = false,
    val speed: Float = 1f,
)

val PLAYBACK_SPEEDS = listOf(0.75f, 1f, 1.25f)

class PlayerActions(
    val onBack: () -> Unit = {},
    val onPlayPause: () -> Unit = {},
    val onSeek: (Long) -> Unit = {},
    val onSpeedChange: (Float) -> Unit = {},
)

/** Réécoute d'un enregistrement : lecture, position, ±10 s et vitesse. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(recording: Recording, today: LocalDate, playback: PlaybackState, actions: PlayerActions) {
    Column(Modifier.fillMaxHeight()) {
        BackTopBar(stringResource(R.string.player_title), actions.onBack)
        FillScrollColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp), spacing = 16.dp) {
            RecordingSummary(recording, today)
            Spacer(Modifier.weight(1f))

            val positionDescription = stringResource(R.string.cd_position)
            Column {
                Slider(
                    value = playback.positionMillis.toFloat(),
                    onValueChange = { actions.onSeek(it.toLong()) },
                    valueRange = 0f..playback.durationMillis.coerceAtLeast(1).toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = Palette.Primary,
                        activeTrackColor = Palette.Primary,
                        inactiveTrackColor = Palette.ProgressTrack,
                    ),
                    modifier = Modifier.semantics { contentDescription = positionDescription },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatPosition(playback.positionMillis / 1000), style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"))
                    Text(formatPosition(playback.durationMillis / 1000), style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = Palette.TextSecondary)
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                JumpButton(stringResource(R.string.action_back_10), stringResource(R.string.cd_back_10)) {
                    actions.onSeek((playback.positionMillis - JUMP_MILLIS).coerceAtLeast(0))
                }
                PlayButton(playback.playing, actions.onPlayPause)
                JumpButton(stringResource(R.string.action_forward_10), stringResource(R.string.cd_forward_10)) {
                    actions.onSeek((playback.positionMillis + JUMP_MILLIS).coerceAtMost(playback.durationMillis))
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.player_speed), style = MaterialTheme.typography.bodyMedium, color = Palette.TextSecondary)
                SingleChoiceSegmentedButtonRow(Modifier.padding(top = 8.dp).fillMaxWidth()) {
                    PLAYBACK_SPEEDS.forEachIndexed { index, speed ->
                        SegmentedButton(
                            selected = playback.speed == speed,
                            onClick = { actions.onSpeedChange(speed) },
                            shape = SegmentedButtonDefaults.itemShape(index, PLAYBACK_SPEEDS.size),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = Palette.PrimaryContainer,
                                activeContentColor = Palette.OnPrimaryContainer,
                                activeBorderColor = Palette.Primary,
                                inactiveBorderColor = Palette.Outline,
                            ),
                        ) {
                            Text(speedLabel(speed), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

private const val JUMP_MILLIS = 10_000L

/** « ×0,75 », « ×1 », « ×1,25 ». */
fun speedLabel(speed: Float): String =
    "×" + (if (speed % 1f == 0f) speed.toInt().toString() else speed.toString().trimEnd('0').replace('.', ','))

@Composable
private fun RecordingSummary(recording: Recording, today: LocalDate) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(dateLabel(recording, today), style = MaterialTheme.typography.headlineSmall)
        Text(durationLabel(recording.durationSeconds), style = MaterialTheme.typography.bodyLarge, color = Palette.TextSecondary)
        MicHistoryChip(recording.micHistory)
    }
}

@Composable
private fun PlayButton(playing: Boolean, onClick: () -> Unit) {
    val description = stringResource(if (playing) R.string.cd_pause_playback else R.string.cd_play)
    Box(Modifier.size(128.dp).background(Palette.PrimaryContainer, CircleShape), contentAlignment = Alignment.Center) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = Palette.Primary,
            contentColor = Color.White,
            modifier = Modifier.size(112.dp).semantics { contentDescription = description },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(56.dp))
            }
        }
    }
}

@Composable
private fun JumpButton(text: String, description: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.size(72.dp).semantics { contentDescription = description },
        shape = CircleShape,
        border = BorderStroke(2.dp, Palette.Primary),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = Palette.PrimaryText),
        contentPadding = PaddingValues(0.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium)
    }
}
