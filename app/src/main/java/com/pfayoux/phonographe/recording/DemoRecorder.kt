package com.pfayoux.phonographe.recording

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import kotlin.random.Random

/**
 * Enregistreur de démonstration : il fait vivre les écrans (bascule vers les appareils,
 * chronomètre, pause, niveau sonore, déconnexion) sans capter ni sauvegarder de son.
 * Les changements de connexion des appareils, eux, sont réels.
 *
 * À remplacer par le vrai moteur audio (étape 3).
 */
class DemoRecorder(
    private val scope: CoroutineScope,
    devicesConnected: StateFlow<Boolean>,
    private val settings: StateFlow<Settings>,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val _state = MutableStateFlow(RecorderState())
    val state: StateFlow<RecorderState> = _state.asStateFlow()

    private val _recordings = MutableStateFlow<List<Recording>>(emptyList())
    val recordings: StateFlow<List<Recording>> = _recordings.asStateFlow()

    private var activation: Job? = null
    private var ticker: Job? = null
    private var startedAt: LocalDateTime? = null

    /** Durée enregistrée avant la dernière reprise, et instant de cette reprise. */
    private var accumulatedMillis = 0L
    private var resumedAtMillis = 0L
    private var usedHearingAids = false
    private var usedPhone = false
    private var nextId = 1L

    init {
        scope.launch { devicesConnected.collect(::onDevicesChanged) }
        scope.launch { settings.collect { if (_state.value.phase == Phase.Idle) refreshIdleMic() } }
    }

    fun start() {
        val current = _state.value
        if (current.phase != Phase.Idle) return
        if (settings.value.micPreference == MicPreference.Phone || !current.devicesConnected) {
            beginRecording(Mic.Phone, alert = null)
            return
        }
        _state.update { it.copy(phase = Phase.Activating, level = SoundLevel.Waiting, alert = null) }
        activation = scope.launch {
            delay(ACTIVATION_MS)
            if (_state.value.devicesConnected) {
                beginRecording(Mic.HearingAids, alert = null)
            } else {
                beginRecording(Mic.Phone, alert = MicAlert.SwitchFailed)
            }
        }
    }

    fun cancel() {
        activation?.cancel()
        _state.update { it.copy(phase = Phase.Idle, level = SoundLevel.Calm) }
        refreshIdleMic()
    }

    /** Après un repli téléphone : nouvel essai sur le micro des appareils. */
    fun retry() {
        val current = _state.value
        if (current.isActive && current.devicesConnected) {
            usedHearingAids = true
            _state.update { it.copy(mic = Mic.HearingAids, alert = null) }
        }
    }

    fun pause() {
        if (_state.value.phase != Phase.Recording) return
        accumulatedMillis += now() - resumedAtMillis
        _state.update { it.copy(phase = Phase.Paused, pauseReason = PauseReason.Manual, level = SoundLevel.Waiting, levels = it.levels.map { 0f }) }
    }

    fun resume() {
        val current = _state.value
        if (current.phase != Phase.Paused || current.pauseReason != PauseReason.Manual) return
        resumedAtMillis = now()
        _state.update { it.copy(phase = Phase.Recording, pauseReason = null) }
    }

    fun stop() {
        val current = _state.value
        if (current.phase == Phase.Activating) return cancel()
        if (!current.isActive) return
        ticker?.cancel()
        val history = when {
            usedHearingAids && usedPhone -> MicHistory.AidsThenPhone
            usedHearingAids -> MicHistory.HearingAids
            else -> MicHistory.Phone
        }
        _recordings.update { list ->
            listOf(Recording(nextId++, startedAt ?: LocalDateTime.now(), elapsedSeconds(), history)) + list
        }
        _state.update {
            it.copy(
                phase = Phase.Idle, alert = null, pauseReason = null, elapsedSeconds = 0,
                level = SoundLevel.Calm, levels = List(RecorderState.LEVEL_BARS) { 0f },
            )
        }
        refreshIdleMic()
    }

    fun delete(recording: Recording) {
        _recordings.update { list -> list.filterNot { it.id == recording.id } }
    }

    private fun elapsedSeconds(): Long {
        val running = if (_state.value.phase == Phase.Recording) now() - resumedAtMillis else 0L
        return (accumulatedMillis + running) / 1000
    }

    private fun beginRecording(mic: Mic, alert: MicAlert?) {
        startedAt = LocalDateTime.now()
        accumulatedMillis = 0
        resumedAtMillis = now()
        usedHearingAids = mic == Mic.HearingAids
        usedPhone = mic == Mic.Phone
        _state.update { it.copy(phase = Phase.Recording, mic = mic, alert = alert, elapsedSeconds = 0, level = SoundLevel.Good) }
        ticker = scope.launch {
            var levels = _state.value.levels
            while (isActive) {
                val s = _state.value
                if (s.phase == Phase.Recording) {
                    val weak = s.alert is MicAlert.Disconnected
                    val next = (Random.nextFloat() * if (weak) 0.35f else 0.95f).coerceAtLeast(0.08f)
                    levels = levels.drop(1) + next
                    _state.update {
                        it.copy(
                            elapsedSeconds = elapsedSeconds(),
                            levels = levels,
                            level = if (weak) SoundLevel.Weak else SoundLevel.Good,
                        )
                    }
                }
                delay(TICK_MS)
            }
        }
    }

    private fun onDevicesChanged(connected: Boolean) {
        val current = _state.value
        _state.update { it.copy(devicesConnected = connected) }
        when (current.phase) {
            Phase.Idle -> refreshIdleMic()
            Phase.Activating -> Unit // l'activation tranchera
            Phase.Recording, Phase.Paused -> when {
                !connected && current.mic == Mic.HearingAids -> {
                    usedPhone = true
                    _state.update { it.copy(mic = Mic.Phone, alert = MicAlert.Disconnected(current.elapsedSeconds)) }
                }
                connected && current.alert is MicAlert.Disconnected &&
                    settings.value.micPreference == MicPreference.HearingAids -> {
                    usedHearingAids = true
                    _state.update { it.copy(mic = Mic.HearingAids, alert = null) }
                }
            }
        }
    }

    private fun refreshIdleMic() {
        _state.update {
            val mic = when (settings.value.micPreference) {
                MicPreference.Phone -> Mic.Phone
                MicPreference.HearingAids -> if (it.devicesConnected) Mic.HearingAids else Mic.Phone
            }
            it.copy(mic = mic, alert = null)
        }
    }

    private companion object {
        const val ACTIVATION_MS = 2_500L
        const val TICK_MS = 150L
    }
}
