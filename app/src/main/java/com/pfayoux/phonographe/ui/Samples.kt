package com.pfayoux.phonographe.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.pfayoux.phonographe.recording.Mic
import com.pfayoux.phonographe.recording.MicAlert
import com.pfayoux.phonographe.recording.MicHistory
import com.pfayoux.phonographe.recording.PauseReason
import com.pfayoux.phonographe.recording.Phase
import com.pfayoux.phonographe.recording.RecorderState
import com.pfayoux.phonographe.recording.Recording
import com.pfayoux.phonographe.recording.Settings
import com.pfayoux.phonographe.recording.SoundLevel
import com.pfayoux.phonographe.ui.screens.DeleteDialog
import com.pfayoux.phonographe.ui.screens.PermissionStatus
import com.pfayoux.phonographe.ui.screens.PermissionsScreen
import com.pfayoux.phonographe.ui.screens.PlaybackState
import com.pfayoux.phonographe.ui.screens.PlayerActions
import com.pfayoux.phonographe.ui.screens.PlayerScreen
import com.pfayoux.phonographe.ui.screens.PermissionsState
import com.pfayoux.phonographe.ui.screens.RecordActions
import com.pfayoux.phonographe.ui.screens.RecordScreen
import com.pfayoux.phonographe.ui.screens.RecordingsScreen
import com.pfayoux.phonographe.ui.screens.SettingsScreen
import com.pfayoux.phonographe.ui.theme.PhonographeTheme
import java.time.LocalDate
import java.time.LocalDateTime

/** Les états des maquettes, pour les aperçus Android Studio et les captures Paparazzi. */
object Samples {
    private val base = listOf(12, 20, 34, 46, 30, 22, 40, 52, 44, 28, 18, 26, 38, 48, 36, 24, 14, 20, 32, 42, 30, 18, 10, 16, 24, 14, 8, 6)
    private val bars = base.map { it / 56f }

    val ready = RecorderState(levels = bars)
    val activating = RecorderState(phase = Phase.Activating, level = SoundLevel.Waiting, levels = bars)
    val recording = RecorderState(phase = Phase.Recording, elapsedSeconds = 754, level = SoundLevel.Good, levels = bars)
    val fallback = RecorderState(
        phase = Phase.Recording, mic = Mic.Phone, alert = MicAlert.SwitchFailed,
        elapsedSeconds = 7, level = SoundLevel.Good, levels = bars.map { it * 0.85f },
    )
    val disconnected = RecorderState(
        phase = Phase.Recording, devicesConnected = false, mic = Mic.Phone, alert = MicAlert.Disconnected(492),
        elapsedSeconds = 580, level = SoundLevel.Weak, levels = bars.map { it * 0.35f },
    )
    val notConnected = RecorderState(devicesConnected = false, mic = Mic.Phone, levels = bars)
    val paused = recording.copy(phase = Phase.Paused, pauseReason = PauseReason.Manual, level = SoundLevel.Waiting, levels = bars.map { 0f })
    val interrupted = recording.copy(phase = Phase.Paused, pauseReason = PauseReason.Interruption, level = SoundLevel.Waiting, levels = bars.map { 0f })

    /** Les 6 états de l'écran d'enregistrement, dans l'ordre de la maquette. */
    val recordStates = listOf(
        "1_pret" to ready,
        "2_passage_appareils" to activating,
        "3_en_cours" to recording,
        "4_repli_telephone" to fallback,
        "5_deconnexion" to disconnected,
        "6_non_connectes" to notConnected,
        "7_en_pause" to paused,
        "8_pause_appel" to interrupted,
    )

    val today: LocalDate = LocalDate.of(2026, 11, 2)
    val recordings = listOf(
        Recording(1, LocalDateTime.of(2026, 11, 2, 14, 32), 754, MicHistory.HearingAids),
        Recording(2, LocalDateTime.of(2026, 11, 1, 9, 5), 2462, MicHistory.AidsThenPhone),
        Recording(3, LocalDateTime.of(2026, 10, 28, 17, 48), 195, MicHistory.Phone),
        Recording(4, LocalDateTime.of(2026, 9, 14, 10, 2), 1310, null),
    )
}

@Composable
fun SamplePermissions(microphone: PermissionStatus = PermissionStatus.Granted, notifications: PermissionStatus = PermissionStatus.Askable) =
    PermissionsScreen(
        permissions = PermissionsState(microphone, notifications),
        onRequestMicrophone = {}, onRequestNotifications = {}, onOpenAppSettings = {}, onContinue = {},
    )

@Composable
fun SampleRecordings() = RecordingsScreen(Samples.recordings, Samples.today, onBack = {}, onListen = {}, onShare = {}, onDelete = {})

@Composable
fun SampleDeleteDialog() = DeleteDialog(label = "Aujourd'hui, 14:32", onConfirm = {}, onDismiss = {})

@Composable
fun SamplePlayer() = PlayerScreen(
    recording = Samples.recordings[0],
    today = Samples.today,
    playback = PlaybackState(positionMillis = 192_000, durationMillis = 754_000, playing = true),
    actions = PlayerActions(),
)

@Composable
fun SampleSettings() = SettingsScreen(
    settings = Settings(), saveFolder = "Téléphone › Recordings › Enregistreur",
    onBack = {}, onMicPreferenceChange = {}, onVibrationsChange = {},
)

private const val W = 411
private const val H = 923

@Preview(widthDp = W, heightDp = H, showBackground = true, backgroundColor = 0xFFFCFCFD)
@Composable
private fun PreviewReady() = PhonographeTheme { RecordScreen(Samples.ready, RecordActions()) }

@Preview(widthDp = W, heightDp = H, showBackground = true, backgroundColor = 0xFFFCFCFD)
@Composable
private fun PreviewRecording() = PhonographeTheme { RecordScreen(Samples.recording, RecordActions()) }

@Preview(widthDp = W, heightDp = H, showBackground = true, backgroundColor = 0xFFFCFCFD)
@Composable
private fun PreviewPaused() = PhonographeTheme { RecordScreen(Samples.paused, RecordActions()) }

@Preview(widthDp = W, heightDp = H, showBackground = true, backgroundColor = 0xFFFCFCFD)
@Composable
private fun PreviewPermissions() = PhonographeTheme { SamplePermissions() }

@Preview(widthDp = W, heightDp = H, showBackground = true, backgroundColor = 0xFFFCFCFD)
@Composable
private fun PreviewRecordings() = PhonographeTheme { SampleRecordings() }

@Preview(widthDp = W, heightDp = H, showBackground = true, backgroundColor = 0xFFFCFCFD)
@Composable
private fun PreviewPlayer() = PhonographeTheme { SamplePlayer() }

@Preview(widthDp = W, heightDp = H, showBackground = true, backgroundColor = 0xFFFCFCFD)
@Composable
private fun PreviewSettings() = PhonographeTheme { SampleSettings() }
