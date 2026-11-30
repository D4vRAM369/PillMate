package com.d4vram.pillmate2.data.demo

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoDataTest {
    private val now = LocalDateTime.of(2026, 11, 29, 18, 0)
    private val set = DemoData.build(now, DemoNames("Ibuprofen", "Paracetamol", "Omeprazole", "Loratadine"))

    @Test fun allIdsArePrefixed() {
        assertTrue(set.medications.all { isDemoId(it.id) })
        assertTrue(set.history.all { isDemoId(it.id) && isDemoId(it.medicationId) })
    }

    @Test fun fourMedicationsNoReminders() {
        assertEquals(listOf("demo-ibu", "demo-par", "demo-ome", "demo-lor"), set.medications.map { it.id })
        assertTrue(set.medications.none { it.reminderEnabled })
    }

    @Test fun historyWithinLast21DaysAndNotFuture() {
        val ts = set.history.map { LocalDateTime.parse(it.timestampIso) }
        assertTrue(ts.all { !it.isAfter(now) && !it.toLocalDate().isBefore(now.toLocalDate().minusDays(20)) })
        assertTrue(set.history.size in 80..140)
    }

    @Test fun deterministic() {
        assertEquals(set.history.map { it.timestampIso },
            DemoData.build(now, DemoNames("a", "b", "c", "d")).history.map { it.timestampIso })
    }

    @Test fun takenTodayIsCumulativeTotalAndLastTakenIsLatest() {
        set.medications.forEach { med ->
            val mine = set.history.filter { it.medicationId == med.id }
            assertEquals(mine.size.toDouble(), med.takenToday, 0.0)
            assertEquals(mine.maxOf { it.timestampIso }, med.lastTaken)
        }
    }
}
