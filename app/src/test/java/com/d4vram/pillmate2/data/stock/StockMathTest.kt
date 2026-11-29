package com.d4vram.pillmate2.data.stock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StockMathTest {
    private val base = StockItem(units = 6.0, threshold = 5.0, warned = false, setAtMs = 1_000)

    @Test fun consume_crossingThreshold_notifiesOnce() {
        val (after, notify) = StockMath.consume(base, 1.0)
        assertEquals(5.0, after.units, 0.0); assertTrue(notify); assertTrue(after.warned)
        assertFalse(StockMath.consume(after, 1.0).second)
    }
    @Test fun consume_neverBelowZero() = assertEquals(0.0, StockMath.consume(base, 10.0).first.units, 0.0)
    @Test fun consume_quarterDose() = assertEquals(5.75, StockMath.consume(base, 0.25).first.units, 1e-9)
    @Test fun returnsOnDelete_onlyAfterSetAt() {
        assertEquals(6.0, StockMath.restore(base, 1.0, entryTimestampMs = 999).units, 0.0)
        assertEquals(7.0, StockMath.restore(base, 1.0, entryTimestampMs = 1_000).units, 0.0)
    }
    @Test fun restore_aboveThreshold_resetsWarned() {
        val low = base.copy(units = 5.0, warned = true)
        assertFalse(StockMath.restore(low, 1.0, 2_000).warned)
    }
    @Test fun parseStockUnits_acceptsCommaDotAndZero() {
        assertEquals(12.5, StockMath.parseStockUnits("12,5")!!, 0.0)
        assertEquals(12.5, StockMath.parseStockUnits("12.5")!!, 0.0)
        assertEquals(0.0, StockMath.parseStockUnits("0")!!, 0.0)
    }
    @Test fun parseStockUnits_rejectsNegativeAndText() {
        assertNull(StockMath.parseStockUnits("-1")); assertNull(StockMath.parseStockUnits("abc"))
        assertNull(StockMath.parseStockUnits(""))
    }
}
