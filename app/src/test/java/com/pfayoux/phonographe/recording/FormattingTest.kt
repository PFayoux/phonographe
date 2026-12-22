package com.pfayoux.phonographe.recording

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class FormattingTest {
    @Test
    fun `le chronomètre affiche heures, minutes et secondes`() {
        assertEquals("00:00:00", formatClock(0))
        assertEquals("00:12:34", formatClock(754))
        assertEquals("01:02:03", formatClock(3723))
    }

    @Test
    fun `la position d'une déconnexion se lit en minutes et secondes`() {
        assertEquals("08:12", formatPosition(492))
        assertEquals("1:08:12", formatPosition(4092))
    }

    @Test
    fun `une durée lisible choisit la plus grande unité utile`() {
        assertEquals(ReadableDuration.Seconds(45), readableDuration(45))
        assertEquals(ReadableDuration.Minutes(12, 34), readableDuration(754))
        assertEquals(ReadableDuration.Minutes(41, 2), readableDuration(2462))
        assertEquals(ReadableDuration.Hours(1, 2), readableDuration(3723))
    }

    @Test
    fun `le jour d'un enregistrement est relatif à aujourd'hui`() {
        val today = LocalDate.of(2026, 11, 2)
        assertEquals(RecordingDay.Today, recordingDay(LocalDateTime.of(2026, 11, 2, 14, 32), today))
        assertEquals(RecordingDay.Yesterday, recordingDay(LocalDateTime.of(2026, 11, 1, 9, 5), today))
        assertEquals(RecordingDay.Other("28 oct."), recordingDay(LocalDateTime.of(2026, 10, 28, 17, 48), today))
        assertEquals(RecordingDay.Other("28 oct. 2025"), recordingDay(LocalDateTime.of(2025, 10, 28, 17, 48), today))
        assertEquals("17:48", recordingTime(LocalDateTime.of(2026, 10, 28, 17, 48)))
    }
}
