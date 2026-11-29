package com.d4vram.pillmate2.data.stock

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class StockSafetyTest {

    @Test
    fun failureIsReportedAndSwallowed() = runBlocking {
        var seen: Throwable? = null
        runStockSafely({ seen = it }) { throw IllegalStateException("boom") }
        assertTrue(seen is IllegalStateException)
    }

    @Test(expected = CancellationException::class)
    fun cancellationIsRethrown() {
        runBlocking { runStockSafely({ }) { throw CancellationException("cancelled") } }
    }

    @Test
    fun successDoesNotReport() = runBlocking {
        var called = false
        runStockSafely({ called = true }) { }
        assertEquals(false, called)
    }

    @Test
    fun unparsableTimestampGivesNull() {
        assertNull(entryTimestampMillis("not a date"))
        assertNull(entryTimestampMillis(null))
        assertNull(entryTimestampMillis(""))
    }

    @Test
    fun parsesIsoWithGivenZone() {
        val utc = entryTimestampMillis("2026-01-01T00:00", ZoneId.of("UTC"))
        assertEquals(1767225600000L, utc)
        assertNotNull(entryTimestampMillis("2026-01-01T10:30"))
    }
}
