package com.pfayoux.phonographe.recording

/** Le micro qui capte le son à un instant donné. */
enum class Mic { HearingAids, Phone }

/** Ce que l'enregistreur est en train de faire. */
enum class Phase {
    /** Prêt : rien n'est enregistré. */
    Idle,

    /** Passage aux appareils : le micro des appareils auditifs est en cours d'activation. */
    Activating,

    /** Enregistrement en cours. */
    Recording,

    /** Enregistrement suspendu ; il reprendra dans le même enregistrement. */
    Paused,
}

/** D'où vient une pause. */
enum class PauseReason {
    /** La personne appareillée a touché Pause (écran ou notification). */
    Manual,

    /** Un appel ou une autre application a pris le micro : la reprise sera automatique. */
    Interruption,
}

/** Qualité du son reçu, affichée en toutes lettres au-dessus de l'indicateur de niveau. */
enum class SoundLevel { Calm, Waiting, Good, Weak }

/** Un changement de micro imposé pendant l'enregistrement, signalé par vibrations. */
sealed interface MicAlert {
    val vibrations: Int

    /** Repli téléphone : le micro des appareils n'a pas répondu au démarrage. */
    data object SwitchFailed : MicAlert {
        override val vibrations = 2
    }

    /** Les appareils se sont déconnectés à [atSeconds] secondes du début de l'enregistrement. */
    data class Disconnected(val atSeconds: Long) : MicAlert {
        override val vibrations = 3
    }
}

data class RecorderState(
    val phase: Phase = Phase.Idle,
    val devicesConnected: Boolean = true,
    /** Le micro actif, toujours affiché à l'écran. */
    val mic: Mic = Mic.HearingAids,
    val alert: MicAlert? = null,
    val elapsedSeconds: Long = 0,
    val level: SoundLevel = SoundLevel.Calm,
    /** Hauteurs des barres de l'indicateur de niveau, de 0 à 1, la plus ancienne d'abord. */
    val levels: List<Float> = List(LEVEL_BARS) { 0f },
    /** Renseignée seulement quand [phase] vaut [Phase.Paused]. */
    val pauseReason: PauseReason? = null,
) {
    val isRecording get() = phase == Phase.Recording

    /** En cours ou en pause : un enregistrement est ouvert. */
    val isActive get() = phase == Phase.Recording || phase == Phase.Paused

    companion object {
        const val LEVEL_BARS = 28
    }
}
