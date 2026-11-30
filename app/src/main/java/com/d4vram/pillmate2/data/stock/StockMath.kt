package com.d4vram.pillmate2.data.stock

/** Stock of one medication (or variant), in the same unit as the dose quantity. */
data class StockItem(
    val units: Double,
    val threshold: Double = 5.0,
    val warned: Boolean = false,
    val setAtMs: Long
)

/** Pure stock rules, no Android dependencies. */
object StockMath {

    /** Subtracts [qty] (never below 0). Returns the new item and whether to notify. */
    fun consume(item: StockItem, qty: Double): Pair<StockItem, Boolean> {
        val after = maxOf(0.0, item.units - qty)
        val notify = after <= item.threshold && !item.warned
        val updated = item.copy(units = after, warned = item.warned || notify)
        return updated to notify
    }

    /** Gives [qty] back only if the deleted entry is not older than the last manual stock set. */
    fun restore(item: StockItem, qty: Double, entryTimestampMs: Long): StockItem {
        if (entryTimestampMs < item.setAtMs) return item
        val units = item.units + qty
        return item.copy(
            units = units,
            warned = if (units > item.threshold) false else item.warned
        )
    }

    fun set(units: Double, threshold: Double, nowMs: Long): StockItem =
        StockItem(units = units, threshold = threshold, warned = false, setAtMs = nowMs)

    /** Accepts comma or dot decimals; returns null unless the value is finite and >= 0. */
    fun parseStockUnits(text: String): Double? {
        val value = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
        return if (value.isFinite() && value >= 0.0) value else null
    }

    fun isLow(item: StockItem): Boolean = item.units <= item.threshold
}
