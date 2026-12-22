package com.pfayoux.phonographe.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.pfayoux.phonographe.MainActivity
import com.pfayoux.phonographe.PhonographeApp
import com.pfayoux.phonographe.R
import com.pfayoux.phonographe.recording.Mic
import com.pfayoux.phonographe.recording.MicAlert
import com.pfayoux.phonographe.recording.PauseReason
import com.pfayoux.phonographe.recording.formatClock

/**
 * Notifications visibles sur l'écran verrouillé (maquette G) :
 * l'enregistrement en cours, avec le micro actif, et chaque changement de micro.
 */
class RecordingNotifications(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val system = context.getSystemService(NotificationManager::class.java)
        // Aucun son : tout s'affiche ou vibre, et les vibrations sont gérées par l'application.
        system.createNotificationChannel(
            NotificationChannel(CHANNEL_RECORDING, context.getString(R.string.channel_recording), NotificationManager.IMPORTANCE_DEFAULT).apply {
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
        )
        system.createNotificationChannel(
            NotificationChannel(CHANNEL_MIC_CHANGES, context.getString(R.string.channel_mic_changes), NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
        )
    }

    /** L'enregistrement en cours ou en pause : chronomètre, micro actif, et boutons utilisables écran verrouillé. */
    fun showRecording(elapsedSeconds: Long, mic: Mic, pauseReason: PauseReason?) {
        if (!canNotify()) return
        val clock = formatClock(elapsedSeconds)
        val title = when (pauseReason) {
            null -> context.getString(R.string.notif_recording_title, clock)
            PauseReason.Manual -> context.getString(R.string.notif_paused_title, clock)
            PauseReason.Interruption -> context.getString(R.string.notif_paused_interruption_title, clock)
        }
        val builder = NotificationCompat.Builder(context, CHANNEL_RECORDING)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.record))
            .setSubText(context.getString(R.string.notif_ongoing))
            .setContentTitle(title)
            .setContentText(context.getString(if (mic == Mic.HearingAids) R.string.notif_mic_hearing_aids else R.string.notif_mic_phone))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setContentIntent(openApp())
            .addAction(0, context.getString(R.string.action_stop), command(RecorderCommandReceiver.ACTION_STOP))
        when (pauseReason) {
            null -> builder.addAction(0, context.getString(R.string.action_pause), command(RecorderCommandReceiver.ACTION_PAUSE))
            PauseReason.Manual -> builder.addAction(0, context.getString(R.string.action_resume), command(RecorderCommandReceiver.ACTION_RESUME))
            PauseReason.Interruption -> Unit // la reprise est automatique
        }
        builder.addAction(0, context.getString(R.string.action_open), openApp())
        notify(ID_RECORDING, builder.build())
    }

    fun showMicChanged(alert: MicAlert) {
        if (!canNotify()) return
        val body = when (alert) {
            is MicAlert.Disconnected -> R.string.notif_switch_disconnected
            MicAlert.SwitchFailed -> R.string.notif_switch_failed
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_MIC_CHANGES)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.warn))
            .setContentTitle(context.getString(R.string.notif_switch_title))
            .setContentText(context.getString(body))
            .setStyle(NotificationCompat.BigTextStyle().bigText(context.getString(body)))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(openApp())
            .build()
        notify(ID_MIC_CHANGE, notification)
    }

    fun cancelAll() {
        manager.cancel(ID_RECORDING)
        manager.cancel(ID_MIC_CHANGE)
    }

    private fun canNotify() = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    @Suppress("MissingPermission") // vérifiée par canNotify()
    private fun notify(id: Int, notification: Notification) = manager.notify(id, notification)

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun command(action: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        action.hashCode(),
        Intent(context, RecorderCommandReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val CHANNEL_RECORDING = "recording"
        const val CHANNEL_MIC_CHANGES = "mic_changes"
        const val ID_RECORDING = 1
        const val ID_MIC_CHANGE = 2
    }
}

/** Boutons Arrêter, Pause et Reprendre de la notification. */
class RecorderCommandReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val recorder = (context.applicationContext as PhonographeApp).recorder
        when (intent.action) {
            ACTION_STOP -> recorder.stop()
            ACTION_PAUSE -> recorder.pause()
            ACTION_RESUME -> recorder.resume()
        }
    }

    companion object {
        const val ACTION_STOP = "com.pfayoux.phonographe.STOP"
        const val ACTION_PAUSE = "com.pfayoux.phonographe.PAUSE"
        const val ACTION_RESUME = "com.pfayoux.phonographe.RESUME"
    }
}
