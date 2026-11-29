package com.d4vram.pillmate2.notifications

import java.util.Calendar

/**
 * Varias horas de recordatorio por medicamento, guardadas en `scheduleTime`
 * separadas por `|` (p. ej. "08:00|14:30"). Una sola hora ("08:00") sigue siendo válida.
 */
object ReminderTimes {

    private const val SEPARATOR = "|"

    private val dayMapping = mapOf(
        "L" to Calendar.MONDAY,
        "M" to Calendar.TUESDAY,
        "X" to Calendar.WEDNESDAY,
        "J" to Calendar.THURSDAY,
        "V" to Calendar.FRIDAY,
        "S" to Calendar.SATURDAY,
        "D" to Calendar.SUNDAY
    )

    /** Lee "HH:mm|HH:mm": ignora partes inválidas, ordena y quita duplicados. */
    fun parse(raw: String?): List<Pair<Int, Int>> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(SEPARATOR)
            .mapNotNull { part ->
                val pieces = part.trim().split(":")
                if (pieces.size != 2) return@mapNotNull null
                val hour = pieces[0].toIntOrNull() ?: return@mapNotNull null
                val minute = pieces[1].toIntOrNull() ?: return@mapNotNull null
                if (hour in 0..23 && minute in 0..59) hour to minute else null
            }
            .distinct()
            .sortedWith(compareBy({ it.first }, { it.second }))
    }

    /** Inverso de [parse]; lista vacía → null. */
    fun format(times: List<Pair<Int, Int>>): String? {
        if (times.isEmpty()) return null
        return times
            .distinct()
            .sortedWith(compareBy({ it.first }, { it.second }))
            .joinToString(SEPARATOR) { "%02d:%02d".format(it.first, it.second) }
    }

    /**
     * Horas a guardar: los chips mandan. La hora de los campos HH/mm solo se suma si los chips
     * están vacíos o si el usuario tocó los campos desde la última vez que añadió una hora.
     */
    fun timesToSave(chips: List<Pair<Int, Int>>, pending: Pair<Int, Int>?, fieldsTouched: Boolean): List<Pair<Int, Int>> {
        val extra = if (pending != null && (chips.isEmpty() || fieldsTouched)) listOf(pending) else emptyList()
        return parse(format(chips + extra))
    }

    /** Texto para mostrar: "08:00 · 14:00". */
    fun display(raw: String?): String =
        parse(raw).joinToString(" · ") { "%02d:%02d".format(it.first, it.second) }

    /**
     * Próximo disparo (ms) de todas las horas: el mínimo, estrictamente posterior a [now].
     * [scheduleDays] vacío = todos los días. Lista vacía o días sin ninguno válido → null.
     */
    fun nextTrigger(times: List<Pair<Int, Int>>, scheduleDays: List<String>, now: Calendar): Long? {
        if (times.isEmpty()) return null
        val validDays = scheduleDays.mapNotNull { dayMapping[it] }.toSet()
        if (scheduleDays.isNotEmpty() && validDays.isEmpty()) return null

        return times.mapNotNull { (hour, minute) ->
            // Hoy y hasta 7 días adelante: siempre cae algún día válido en esa ventana
            (0..7).firstNotNullOfOrNull { daysAhead ->
                val candidate = (now.clone() as Calendar).apply {
                    add(Calendar.DAY_OF_YEAR, daysAhead)
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val dayOk = validDays.isEmpty() || candidate.get(Calendar.DAY_OF_WEEK) in validDays
                if (dayOk && candidate.after(now)) candidate.timeInMillis else null
            }
        }.minOrNull()
    }
}
