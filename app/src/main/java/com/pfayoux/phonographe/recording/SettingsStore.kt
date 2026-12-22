package com.pfayoux.phonographe.recording

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Réglages, gardés d'un lancement à l'autre. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(
        Settings(
            micPreference = prefs.getString(KEY_MIC, null)?.let { runCatching { MicPreference.valueOf(it) }.getOrNull() }
                ?: MicPreference.HearingAids,
            vibrations = prefs.getBoolean(KEY_VIBRATIONS, true),
        ),
    )
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    fun update(transform: (Settings) -> Settings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString(KEY_MIC, next.micPreference.name)
            .putBoolean(KEY_VIBRATIONS, next.vibrations)
            .apply()
    }

    private companion object {
        const val KEY_MIC = "mic_preference"
        const val KEY_VIBRATIONS = "vibrations"
    }
}
