package com.pfayoux.phonographe.recording

import java.time.LocalDateTime

/** Par quels micros est passé un enregistrement terminé. */
enum class MicHistory { HearingAids, AidsThenPhone, Phone }

data class Recording(
    val id: Long,
    val startedAt: LocalDateTime,
    val durationSeconds: Long,
    /** Null quand l'information est perdue (fichier retrouvé après une réinstallation). */
    val micHistory: MicHistory?,
)

enum class MicPreference {
    /** Vos appareils s'ils sont connectés, sinon le téléphone, avec un avertissement à chaque changement. */
    HearingAids,

    /** Toujours le micro du téléphone. */
    Phone,
}

data class Settings(
    val micPreference: MicPreference = MicPreference.HearingAids,
    val vibrations: Boolean = true,
)
