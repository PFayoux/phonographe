package com.pfayoux.phonographe

import android.app.Application
import com.pfayoux.phonographe.devices.HearingDevices
import com.pfayoux.phonographe.feedback.Haptics
import com.pfayoux.phonographe.notifications.RecordingNotifications
import com.pfayoux.phonographe.recording.DemoRecorder
import com.pfayoux.phonographe.recording.Mic
import com.pfayoux.phonographe.recording.PauseReason
import com.pfayoux.phonographe.recording.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class PhonographeApp : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var settingsStore: SettingsStore
        private set
    lateinit var recorder: DemoRecorder
        private set

    override fun onCreate() {
        super.onCreate()
        settingsStore = SettingsStore(this)
        recorder = DemoRecorder(scope, HearingDevices(this).connected, settingsStore.settings)

        val notifications = RecordingNotifications(this).apply { createChannels() }
        val haptics = Haptics(this)

        // Notification d'écran verrouillé, mise à jour à chaque seconde et à chaque changement de micro.
        scope.launch {
            recorder.state
                .map { NotificationContent(it.isActive, it.elapsedSeconds, it.mic, it.pauseReason) }
                .distinctUntilChanged()
                .collect { c ->
                    if (c.active) notifications.showRecording(c.elapsedSeconds, c.mic, c.pauseReason) else notifications.cancelAll()
                }
        }
        // Chaque changement de micro imposé vibre et s'affiche sur l'écran verrouillé.
        scope.launch {
            recorder.state.map { it.alert }.distinctUntilChanged().collect { alert ->
                if (alert != null) {
                    if (settingsStore.settings.value.vibrations) haptics.pulses(alert.vibrations)
                    notifications.showMicChanged(alert)
                }
            }
        }
    }
}

private data class NotificationContent(val active: Boolean, val elapsedSeconds: Long, val mic: Mic, val pauseReason: PauseReason?)
