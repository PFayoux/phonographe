package com.pfayoux.phonographe

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pfayoux.phonographe.diagnostic.MicDiagnosticScreen
import com.pfayoux.phonographe.recording.Recording
import com.pfayoux.phonographe.ui.screens.PermissionStatus
import com.pfayoux.phonographe.ui.screens.PermissionsScreen
import com.pfayoux.phonographe.ui.screens.PermissionsState
import com.pfayoux.phonographe.ui.screens.PlaybackState
import com.pfayoux.phonographe.ui.screens.PlayerActions
import com.pfayoux.phonographe.ui.screens.PlayerScreen
import com.pfayoux.phonographe.ui.screens.RecordActions
import com.pfayoux.phonographe.ui.screens.RecordScreen
import com.pfayoux.phonographe.ui.screens.RecordingsScreen
import com.pfayoux.phonographe.ui.screens.SettingsScreen
import com.pfayoux.phonographe.ui.theme.PhonographeTheme
import kotlinx.coroutines.delay
import java.time.LocalDate

enum class Screen { Permissions, Record, Recordings, Player, Settings, Diagnostic }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as PhonographeApp
        setContent {
            PhonographeTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AppContent(app, Modifier.safeDrawingPadding())
                }
            }
        }
    }
}

@Composable
private fun AppContent(app: PhonographeApp, modifier: Modifier) {
    val context = LocalContext.current
    val recorder = app.recorder
    val store = app.settingsStore
    val state by recorder.state.collectAsStateWithLifecycle()
    val settings by store.settings.collectAsStateWithLifecycle()
    val recordings by recorder.recordings.collectAsStateWithLifecycle()

    // Autorisations refusées pour de bon : Android ne les redemandera plus, seuls ses réglages le peuvent.
    var micBlocked by rememberSaveable { mutableStateOf(false) }
    var notificationsBlocked by rememberSaveable { mutableStateOf(false) }
    var permissions by remember { mutableStateOf(readPermissions(context, micBlocked, notificationsBlocked)) }
    fun refreshPermissions() {
        permissions = readPermissions(context, micBlocked, notificationsBlocked)
    }

    var screen by rememberSaveable {
        mutableStateOf(if (permissions.microphone == PermissionStatus.Granted) Screen.Record else Screen.Permissions)
    }
    var playingId by rememberSaveable { mutableLongStateOf(-1L) }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        micBlocked = !granted && !shouldShowRationale(context, Manifest.permission.RECORD_AUDIO)
        refreshPermissions()
    }
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsBlocked = !granted && !shouldShowRationale(context, Manifest.permission.POST_NOTIFICATIONS)
        refreshPermissions()
    }

    // Retour des réglages Android, ou micro retiré pendant que l'appli était en arrière-plan.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        refreshPermissions()
        if (permissions.microphone != PermissionStatus.Granted && !state.isActive) screen = Screen.Permissions
    }

    BackHandler(enabled = screen == Screen.Player) { screen = Screen.Recordings }
    BackHandler(enabled = screen in setOf(Screen.Recordings, Screen.Settings, Screen.Diagnostic)) { screen = Screen.Record }

    Box(modifier) {
        when (screen) {
            Screen.Permissions -> PermissionsScreen(
                permissions = permissions,
                onRequestMicrophone = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                onRequestNotifications = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                onOpenAppSettings = { openAppSettings(context) },
                onContinue = { screen = Screen.Record },
            )

            Screen.Record -> RecordScreen(
                state = state,
                actions = RecordActions(
                    onStart = recorder::start,
                    onCancel = recorder::cancel,
                    onStop = recorder::stop,
                    onRetry = recorder::retry,
                    onPause = recorder::pause,
                    onResume = recorder::resume,
                    onOpenRecordings = { screen = Screen.Recordings },
                    onOpenSettings = { screen = Screen.Settings },
                    onOpenBluetoothSettings = {
                        context.startActivity(Intent(AndroidSettings.ACTION_BLUETOOTH_SETTINGS))
                    },
                    onOpenDiagnostic = { screen = Screen.Diagnostic },
                ),
            )

            Screen.Recordings -> RecordingsScreen(
                recordings = recordings,
                today = LocalDate.now(),
                onBack = { screen = Screen.Record },
                onListen = {
                    playingId = it.id
                    screen = Screen.Player
                },
                onShare = { },
                onDelete = recorder::delete,
            )

            Screen.Player -> {
                val recording = recordings.firstOrNull { it.id == playingId }
                if (recording == null) {
                    LaunchedEffect(Unit) { screen = Screen.Recordings }
                } else {
                    DemoPlayer(recording, onBack = { screen = Screen.Recordings })
                }
            }

            Screen.Diagnostic -> MicDiagnosticScreen(onBack = { screen = Screen.Record })

            Screen.Settings -> SettingsScreen(
                settings = settings,
                saveFolder = stringResource(R.string.settings_folder_default),
                onBack = { screen = Screen.Record },
                onMicPreferenceChange = { pref -> store.update { it.copy(micPreference = pref) } },
                onVibrationsChange = { on -> store.update { it.copy(vibrations = on) } },
            )
        }
    }
}

/** Lecteur de démonstration : fait avancer la position sans son, en attendant le vrai lecteur (étape 4). */
@Composable
private fun DemoPlayer(recording: Recording, onBack: () -> Unit) {
    var playback by remember(recording.id) { mutableStateOf(PlaybackState(durationMillis = recording.durationSeconds * 1000)) }
    LaunchedEffect(playback.playing, playback.speed) {
        while (playback.playing) {
            delay(100)
            val next = playback.positionMillis + (100 * playback.speed).toLong()
            playback = if (next >= playback.durationMillis) {
                playback.copy(positionMillis = playback.durationMillis, playing = false)
            } else {
                playback.copy(positionMillis = next)
            }
        }
    }
    PlayerScreen(
        recording = recording,
        today = LocalDate.now(),
        playback = playback,
        actions = PlayerActions(
            onBack = onBack,
            onPlayPause = {
                playback = if (!playback.playing && playback.positionMillis >= playback.durationMillis) {
                    playback.copy(positionMillis = 0, playing = true)
                } else {
                    playback.copy(playing = !playback.playing)
                }
            },
            onSeek = { playback = playback.copy(positionMillis = it) },
            onSpeedChange = { playback = playback.copy(speed = it) },
        ),
    )
}

private fun readPermissions(context: Context, micBlocked: Boolean, notificationsBlocked: Boolean) = PermissionsState(
    microphone = status(context, Manifest.permission.RECORD_AUDIO, micBlocked),
    notifications = status(context, Manifest.permission.POST_NOTIFICATIONS, notificationsBlocked),
)

private fun status(context: Context, permission: String, blocked: Boolean) = when {
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED -> PermissionStatus.Granted
    blocked -> PermissionStatus.Blocked
    else -> PermissionStatus.Askable
}

private fun shouldShowRationale(context: Context, permission: String) =
    (context as? Activity)?.shouldShowRequestPermissionRationale(permission) ?: false

private fun openAppSettings(context: Context) {
    context.startActivity(
        Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
    )
}
