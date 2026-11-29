package com.d4vram.pillmate2.data.demo

import com.d4vram.pillmate2.data.formatDate
import com.d4vram.pillmate2.data.formatTime
import com.d4vram.pillmate2.data.local.HistoryEntryEntity
import com.d4vram.pillmate2.data.local.MedicationEntity
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.random.Random

const val DEMO_PREFIX = "demo-"

fun isDemoId(id: String): Boolean = id.startsWith(DEMO_PREFIX)

const val DEMO_IBUPROFEN_ID = "demo-ibu"
const val DEMO_PARACETAMOL_ID = "demo-par"

data class DemoNames(
    val ibuprofen: String,
    val paracetamol: String,
    val omeprazole: String,
    val loratadine: String
)

data class DemoSet(
    val medications: List<MedicationEntity>,
    val history: List<HistoryEntryEntity>
)

/** Port of docs/tools/demo_db.py: four generic medications and ~3 weeks of invented intakes. */
object DemoData {
    private const val DAYS = 21
    private const val EMOJI = "💊"
    private val MINUTES = listOf(0, 5, 10, 20, 35, 50)

    private class Spec(
        val id: String,
        val name: String,
        val dose: String,
        val type: String,
        val colorArgb: Int,
        val hours: List<Int>
    )

    fun build(now: LocalDateTime, names: DemoNames): DemoSet {
        val specs = listOf(
            Spec(DEMO_IBUPROFEN_ID, names.ibuprofen, "400mg", "Comprimido", 0xFF6366F1.toInt(), listOf(9, 14, 21)),
            Spec(DEMO_PARACETAMOL_ID, names.paracetamol, "1g", "Comprimido", 0xFF10B981.toInt(), listOf(8, 13, 20)),
            Spec("demo-ome", names.omeprazole, "20mg", "Cápsula", 0xFFF59E0B.toInt(), listOf(8)),
            Spec("demo-lor", names.loratadine, "10mg", "Comprimido", 0xFFEF4444.toInt(), listOf(10))
        )
        val random = Random(42)
        val history = mutableListOf<HistoryEntryEntity>()
        var n = 0
        for (d in DAYS - 1 downTo 0) {
            val day = now.toLocalDate().minusDays(d.toLong())
            for (spec in specs) {
                for (hour in spec.hours) {
                    if (random.nextDouble() < 0.3) continue
                    val ts = day.atTime(hour, MINUTES[random.nextInt(MINUTES.size)])
                    if (ts.isAfter(now)) continue
                    n++
                    history += HistoryEntryEntity(
                        id = "demo-h-$n",
                        medicationId = spec.id,
                        medicationName = spec.name,
                        time = formatTime(ts),
                        date = formatDate(ts, now),
                        colorArgb = spec.colorArgb,
                        emoji = EMOJI,
                        quantity = 1.0,
                        notes = "",
                        timestampIso = ts.toString(),
                        dose = spec.dose
                    )
                }
            }
        }
        val createdAt = now.minusDays(DAYS + 5L).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val medications = specs.mapIndexed { index, spec ->
            val mine = history.filter { it.medicationId == spec.id }
            MedicationEntity(
                id = spec.id,
                name = spec.name,
                dose = spec.dose,
                type = spec.type,
                colorArgb = spec.colorArgb,
                emoji = EMOJI,
                // Legacy field: cumulative quantity taken (CSV: totalTaken), not today's count.
                takenToday = mine.sumOf { it.quantity },
                dailyGoal = 0,
                lastTaken = mine.maxOfOrNull { it.timestampIso },
                sortOrder = index,
                reminderEnabled = false,
                createdAt = createdAt
            )
        }
        return DemoSet(medications, history)
    }
}
