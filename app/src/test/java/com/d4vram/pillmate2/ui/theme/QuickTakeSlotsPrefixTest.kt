package com.d4vram.pillmate2.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickTakeSlotsPrefixTest {
    @Test fun clearSlotsWithPrefix_emptiesOnlyDemo() {
        assertEquals(listOf(null, "real", null, null),
            listOf("demo-ibu", "real", null, "demo-par").clearingPrefix("demo-"))
    }
}
