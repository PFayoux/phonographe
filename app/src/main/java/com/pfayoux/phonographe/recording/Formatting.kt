package com.pfayoux.phonographe.recording

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Durée du chronomètre : 00:12:34. */
fun formatClock(seconds: Long): String =
    "%02d:%02d:%02d".format(Locale.ROOT, seconds / 3600, seconds / 60 % 60, seconds % 60)

/** Position dans l'enregistrement : 08:12, ou 1:08:12 au-delà d'une heure. */
fun formatPosition(seconds: Long): String =
    if (seconds >= 3600) {
        "%d:%02d:%02d".format(Locale.ROOT, seconds / 3600, seconds / 60 % 60, seconds % 60)
    } else {
        "%02d:%02d".format(Locale.ROOT, seconds / 60, seconds % 60)
    }

/** Les morceaux d'une durée lisible : « 12 min 34 s », « 1 h 02 min », « 45 s ». */
sealed interface ReadableDuration {
    data class Seconds(val s: Long) : ReadableDuration
    data class Minutes(val min: Long, val s: Long) : ReadableDuration
    data class Hours(val h: Long, val min: Long) : ReadableDuration
}

fun readableDuration(seconds: Long): ReadableDuration = when {
    seconds < 60 -> ReadableDuration.Seconds(seconds)
    seconds < 3600 -> ReadableDuration.Minutes(seconds / 60, seconds % 60)
    else -> ReadableDuration.Hours(seconds / 3600, seconds / 60 % 60)
}

/** Le jour d'un enregistrement, relatif à aujourd'hui. */
sealed interface RecordingDay {
    data object Today : RecordingDay
    data object Yesterday : RecordingDay

    /** « 28 oct. », avec l'année si ce n'est pas l'année en cours. */
    data class Other(val label: String) : RecordingDay
}

private val FRENCH = Locale.FRANCE
private val DAY_MONTH = DateTimeFormatter.ofPattern("d MMM", FRENCH)
private val DAY_MONTH_YEAR = DateTimeFormatter.ofPattern("d MMM yyyy", FRENCH)
private val HOUR_MINUTE = DateTimeFormatter.ofPattern("HH:mm", FRENCH)

fun recordingDay(at: LocalDateTime, today: LocalDate): RecordingDay {
    val day = at.toLocalDate()
    return when {
        day == today -> RecordingDay.Today
        day == today.minusDays(1) -> RecordingDay.Yesterday
        day.year == today.year -> RecordingDay.Other(DAY_MONTH.format(day))
        else -> RecordingDay.Other(DAY_MONTH_YEAR.format(day))
    }
}

fun recordingTime(at: LocalDateTime): String = HOUR_MINUTE.format(at)
