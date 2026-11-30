package com.d4vram.pillmate2.data.demo

import org.junit.Assert.assertEquals
import org.junit.Test

class DemoSeedActionTest {
    @Test fun flagSetSkips() =
        assertEquals(SeedAction.Skip, demoSeedAction(true, emptyList()))

    @Test fun emptyDatabaseSeeds() =
        assertEquals(SeedAction.Seed, demoSeedAction(false, emptyList()))

    @Test fun onlyDemoRowsWithoutFlagFinishes() =
        assertEquals(SeedAction.FinishOnly, demoSeedAction(false, listOf("demo-ibu", "demo-par")))

    @Test fun anyRealRowSkips() {
        assertEquals(SeedAction.Skip, demoSeedAction(false, listOf("abc")))
        assertEquals(SeedAction.Skip, demoSeedAction(false, listOf("demo-ibu", "abc")))
    }
}
