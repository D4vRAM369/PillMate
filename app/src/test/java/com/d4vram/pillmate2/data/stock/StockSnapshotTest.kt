package com.d4vram.pillmate2.data.stock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class StockSnapshotTest {
    private val snap = StockSnapshot(enabled = true, items = mapOf("a" to StockSnapshotItem(12.5, 5.0)))

    @Test fun roundTrip() = assertEquals(snap, StockSnapshotCodec.decode(StockSnapshotCodec.encode(snap)))

    @Test fun decode_corrupt_returnsNull() = assertNull(StockSnapshotCodec.decode("{not json"))

    @Test fun decode_unknownFields_ok() = assertNotNull(
        StockSnapshotCodec.decode("""{"version":2,"enabled":false,"items":{},"future":1}""")
    )

    @Test fun filterTo_dropsUnknownIds() =
        assertEquals(emptySet<String>(), snap.filterTo(setOf("b")).items.keys)

    @Test fun wholeUnits_roundTrip() {
        val s = snap.copy(wholeUnits = setOf("a", "b"))
        assertEquals(s, StockSnapshotCodec.decode(StockSnapshotCodec.encode(s)))
    }

    // stock.json de 2.1.0 sin el campo: la casilla queda marcada (0,25) en todos
    @Test fun wholeUnits_missingField_isEmpty() = assertEquals(
        emptySet<String>(),
        StockSnapshotCodec.decode("""{"version":1,"enabled":true,"items":{}}""")!!.wholeUnits
    )

    @Test fun filterTo_dropsUnknownWholeUnits() =
        assertEquals(setOf("a"), snap.copy(wholeUnits = setOf("a", "b")).filterTo(setOf("a")).wholeUnits)

    // Solo casillas desmarcadas, sin stock: el ZIP debe llevar stock.json igualmente
    @Test fun isEmpty_falseWithOnlyWholeUnits() =
        assertFalse(StockSnapshot(enabled = false, items = emptyMap(), wholeUnits = setOf("a")).isEmpty())
}
