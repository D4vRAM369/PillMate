package com.d4vram.pillmate2.ui.components

import com.d4vram.pillmate2.data.stock.StockItem
import org.junit.Assert.assertEquals
import org.junit.Test

class StockLabelStateTest {
    private fun item(u: Double) = StockItem(units = u, threshold = 5.0, setAtMs = 0)

    @Test fun zeroIsEmpty() = assertEquals(StockLabelState.Empty, stockLabelState(item(0.0)))
    @Test fun atThresholdIsLow() = assertEquals(StockLabelState.Low(5.0), stockLabelState(item(5.0)))
    @Test fun aboveIsNormal() = assertEquals(StockLabelState.Normal(5.5), stockLabelState(item(5.5)))
}
