package com.d4vram.pillmate2.notifications

import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderTimesTest {

    // Lunes 2026-11-30 a la hora dada
    private fun monday(hour: Int, minute: Int, second: Int = 0): Calendar =
        Calendar.getInstance().apply {
            clear()
            set(2026, Calendar.NOVEMBER, 30, hour, minute, second)
        }

    private fun at(millis: Long): Calendar = Calendar.getInstance().apply { timeInMillis = millis }

    private fun assertAt(millis: Long?, year: Int, month: Int, day: Int, hour: Int, minute: Int) {
        val c = at(millis!!)
        assertEquals(year, c.get(Calendar.YEAR))
        assertEquals(month, c.get(Calendar.MONTH))
        assertEquals(day, c.get(Calendar.DAY_OF_MONTH))
        assertEquals(hour, c.get(Calendar.HOUR_OF_DAY))
        assertEquals(minute, c.get(Calendar.MINUTE))
    }

    @Test
    fun parse_single_time() {
        assertEquals(listOf(8 to 0), ReminderTimes.parse("08:00"))
    }

    @Test
    fun parse_sorts_and_removes_duplicates() {
        assertEquals(listOf(8 to 0, 21 to 0), ReminderTimes.parse("21:00|08:00|08:00"))
    }

    @Test
    fun parse_invalid_input_gives_empty() {
        assertEquals(emptyList<Pair<Int, Int>>(), ReminderTimes.parse(null))
        assertEquals(emptyList<Pair<Int, Int>>(), ReminderTimes.parse(""))
        assertEquals(emptyList<Pair<Int, Int>>(), ReminderTimes.parse("xx|25:00|8"))
    }

    @Test
    fun parse_trims_spaces() {
        assertEquals(listOf(8 to 0, 14 to 30), ReminderTimes.parse("08:00| 14:30 "))
    }

    @Test
    fun format_sorts_and_joins() {
        assertEquals("08:00|14:30", ReminderTimes.format(listOf(14 to 30, 8 to 0)))
        assertEquals("08:00", ReminderTimes.format(listOf(8 to 0)))
        assertNull(ReminderTimes.format(emptyList()))
    }

    @Test
    fun display_joins_with_dot() {
        assertEquals("08:00 · 14:00", ReminderTimes.display("08:00|14:00"))
    }

    private val three = listOf(8 to 0, 14 to 0, 21 to 0)

    @Test
    fun nextTrigger_picks_next_time_today() {
        assertAt(ReminderTimes.nextTrigger(three, emptyList(), monday(10, 0)), 2026, Calendar.NOVEMBER, 30, 14, 0)
    }

    @Test
    fun nextTrigger_after_last_goes_to_tomorrow_first() {
        assertAt(ReminderTimes.nextTrigger(three, emptyList(), monday(22, 0)), 2026, Calendar.DECEMBER, 1, 8, 0)
    }

    @Test
    fun nextTrigger_before_first_is_today() {
        assertAt(ReminderTimes.nextTrigger(three, emptyList(), monday(7, 59)), 2026, Calendar.NOVEMBER, 30, 8, 0)
    }

    @Test
    fun nextTrigger_exact_time_is_skipped() {
        assertAt(ReminderTimes.nextTrigger(three, emptyList(), monday(14, 0)), 2026, Calendar.NOVEMBER, 30, 21, 0)
    }

    @Test
    fun nextTrigger_respects_days() {
        assertAt(ReminderTimes.nextTrigger(three, listOf("L"), monday(22, 0)), 2026, Calendar.DECEMBER, 7, 8, 0)
    }

    @Test
    fun nextTrigger_empty_list_is_null() {
        assertNull(ReminderTimes.nextTrigger(emptyList(), emptyList(), monday(10, 0)))
    }

    @Test
    fun timesToSave_untouched_fields_do_not_add_to_chips() {
        assertEquals(listOf(14 to 0), ReminderTimes.timesToSave(listOf(14 to 0), 8 to 0, fieldsTouched = false))
    }

    @Test
    fun timesToSave_empty_chips_use_pending_default() {
        assertEquals(listOf(8 to 0), ReminderTimes.timesToSave(emptyList(), 8 to 0, fieldsTouched = false))
        assertEquals(emptyList<Pair<Int, Int>>(), ReminderTimes.timesToSave(emptyList(), null, fieldsTouched = false))
    }

    @Test
    fun timesToSave_touched_fields_are_added_and_normalised() {
        assertEquals(listOf(8 to 0, 14 to 0), ReminderTimes.timesToSave(listOf(14 to 0), 8 to 0, fieldsTouched = true))
        assertEquals(listOf(14 to 0), ReminderTimes.timesToSave(listOf(14 to 0), 14 to 0, fieldsTouched = true))
    }
}
