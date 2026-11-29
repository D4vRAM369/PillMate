package com.d4vram.pillmate2.data.stock

import org.junit.Assert.assertEquals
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
}
