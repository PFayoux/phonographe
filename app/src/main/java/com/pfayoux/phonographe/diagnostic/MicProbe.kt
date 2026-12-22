package com.pfayoux.phonographe.diagnostic

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaRecorder
import android.os.Build
import kotlinx.coroutines.delay
import java.io.File

/**
 * Test du micro des appareils (étape 1 du plan) : quels micros Android expose,
 * et lequel capte réellement le son selon la façon de le demander.
 * Outil de diagnostic temporaire, accessible par un appui long sur le titre « Enregistreur ».
 */
class MicProbe(private val context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)

    enum class Strategy(val label: String) {
        /** Micro Bluetooth demandé directement à l'enregistreur, mode audio normal. */
        PreferredDevice("Appareils · micro préféré"),

        /** Appareils choisis comme périphérique de communication, comme pendant un appel. */
        CommunicationDevice("Appareils · mode communication"),

        /** Micro intégré du téléphone, pour comparer. */
        Phone("Téléphone"),
    }

    data class Result(
        val strategy: Strategy,
        val requested: String,
        val routed: String?,
        val peakAmplitude: Int,
        val meanAmplitude: Int,
        val file: File?,
        val error: String?,
    )

    fun inputDevices(): List<AudioDeviceInfo> = audio.getDevices(AudioManager.GET_DEVICES_INPUTS).toList()

    fun communicationDevices(): List<AudioDeviceInfo> = audio.availableCommunicationDevices

    fun report(results: List<Result>): String = buildString {
        appendLine("Téléphone : ${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${Build.DISPLAY}")
        appendLine("Autorisation micro : ${granted(Manifest.permission.RECORD_AUDIO)} · Appareils à proximité : ${granted(Manifest.permission.BLUETOOTH_CONNECT)}")
        appendLine("Mode audio : ${audio.mode} · Périphérique de communication : ${audio.communicationDevice?.let(::describe) ?: "aucun"}")
        appendLine()
        appendLine("Micros (entrées) :")
        inputDevices().forEach { appendLine("  - ${describe(it)}") }
        appendLine("Périphériques de communication disponibles :")
        communicationDevices().forEach { appendLine("  - ${describe(it)}") }
        if (results.isNotEmpty()) {
            appendLine()
            appendLine("Essais :")
            results.forEach { r ->
                appendLine("  - ${r.strategy.label} : demandé ${r.requested}, réellement utilisé ${r.routed ?: "inconnu"}, " +
                    "pic ${r.peakAmplitude}, moyenne ${r.meanAmplitude}" + (r.error?.let { " · ERREUR $it" } ?: ""))
            }
        }
    }

    /** Enregistre [seconds] secondes avec [strategy]. [onTick] reçoit les secondes écoulées et l'amplitude du moment. */
    suspend fun record(strategy: Strategy, seconds: Int = 10, onTick: (Int, Int) -> Unit): Result {
        val target: AudioDeviceInfo? = when (strategy) {
            Strategy.PreferredDevice -> inputDevices().firstBluetooth()
            Strategy.CommunicationDevice -> communicationDevices().firstBluetooth()
            Strategy.Phone -> inputDevices().firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC }
        }
        val requested = target?.let(::describe) ?: "aucun périphérique trouvé"
        if (target == null && strategy != Strategy.Phone) {
            return Result(strategy, requested, null, 0, 0, null, "aucun appareil Bluetooth disponible")
        }

        val file = File(context.cacheDir, "diagnostic-${strategy.name}.m4a").apply { delete() }
        val recorder = MediaRecorder(context)
        var routed: String? = null
        var peak = 0
        var sum = 0L
        var samples = 0
        var error: String? = null
        try {
            if (strategy == Strategy.CommunicationDevice) {
                audio.mode = AudioManager.MODE_IN_COMMUNICATION
                if (!audio.setCommunicationDevice(target!!)) error = "setCommunicationDevice a refusé"
            }
            recorder.setAudioSource(
                if (strategy == Strategy.CommunicationDevice) MediaRecorder.AudioSource.VOICE_COMMUNICATION else MediaRecorder.AudioSource.MIC,
            )
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioChannels(1)
            recorder.setAudioSamplingRate(44_100)
            recorder.setAudioEncodingBitRate(64_000)
            recorder.setOutputFile(file)
            if (target != null) recorder.setPreferredDevice(target)
            recorder.prepare()
            recorder.start()
            recorder.maxAmplitude // remet le compteur à zéro
            repeat(seconds * 10) { i ->
                delay(100)
                val amp = recorder.maxAmplitude
                peak = maxOf(peak, amp)
                sum += amp
                samples++
                if (routed == null) routed = recorder.routedDevice?.let(::describe)
                onTick(i / 10, amp)
            }
            recorder.stop()
        } catch (e: Exception) {
            error = listOfNotNull(error, "${e.javaClass.simpleName}: ${e.message}").joinToString(" · ")
        } finally {
            recorder.release()
            if (strategy == Strategy.CommunicationDevice) {
                audio.clearCommunicationDevice()
                audio.mode = AudioManager.MODE_NORMAL
            }
        }
        return Result(
            strategy = strategy,
            requested = requested,
            routed = routed,
            peakAmplitude = peak,
            meanAmplitude = if (samples == 0) 0 else (sum / samples).toInt(),
            file = file.takeIf { it.exists() && it.length() > 0 },
            error = error,
        )
    }

    private fun List<AudioDeviceInfo>.firstBluetooth(): AudioDeviceInfo? =
        BLUETOOTH_PRIORITY.firstNotNullOfOrNull { type -> firstOrNull { it.type == type } }

    private fun granted(permission: String) =
        if (context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) "oui" else "non"

    companion object {
        private val BLUETOOTH_PRIORITY = listOf(
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_HEARING_AID,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
        )

        fun describe(device: AudioDeviceInfo): String =
            "${typeName(device.type)} « ${device.productName} » (id ${device.id})"

        fun typeName(type: Int): String = when (type) {
            AudioDeviceInfo.TYPE_BUILTIN_MIC -> "micro intégré"
            AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "écouteur interne"
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "haut-parleur"
            AudioDeviceInfo.TYPE_BLE_HEADSET -> "BLE_HEADSET (LE Audio)"
            AudioDeviceInfo.TYPE_BLE_SPEAKER -> "BLE_SPEAKER (LE Audio)"
            AudioDeviceInfo.TYPE_BLE_BROADCAST -> "BLE_BROADCAST (Auracast)"
            AudioDeviceInfo.TYPE_HEARING_AID -> "HEARING_AID (ASHA)"
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "BLUETOOTH_SCO"
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "BLUETOOTH_A2DP"
            AudioDeviceInfo.TYPE_TELEPHONY -> "téléphonie"
            AudioDeviceInfo.TYPE_REMOTE_SUBMIX -> "remote submix"
            AudioDeviceInfo.TYPE_USB_HEADSET -> "casque USB"
            AudioDeviceInfo.TYPE_WIRED_HEADSET -> "casque filaire"
            else -> "type $type"
        }
    }
}
