package com.pfayoux.phonographe.devices

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Suit la connexion des appareils auditifs, d'après les périphériques audio qu'Android annonce.
 * Approximation : un casque Bluetooth (SCO ou LE Audio) compte aussi comme « appareils ».
 */
class HearingDevices(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val _connected = MutableStateFlow(isAnyConnected())
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    init {
        audio.registerAudioDeviceCallback(
            object : AudioDeviceCallback() {
                override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) = refresh()
                override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) = refresh()
            },
            Handler(Looper.getMainLooper()),
        )
    }

    private fun refresh() {
        _connected.value = isAnyConnected()
    }

    private fun isAnyConnected(): Boolean =
        audio.getDevices(AudioManager.GET_DEVICES_ALL).any { it.type in HEARING_TYPES }

    private companion object {
        // Valeurs littérales : TYPE_BLE_HEADSET (26) n'existe qu'à partir d'Android 12.
        val HEARING_TYPES = setOf(
            AudioDeviceInfo.TYPE_HEARING_AID,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            26,
        )
    }
}
