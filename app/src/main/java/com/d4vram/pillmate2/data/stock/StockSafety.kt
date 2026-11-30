package com.d4vram.pillmate2.data.stock

import kotlinx.coroutines.CancellationException
import com.d4vram.pillmate2.data.local.parseTimestampOrNull
import java.time.ZoneId

/**
 * Runs a stock operation without letting its failure escape: stock is secondary and must
 * never fail or roll back a dose record. Cancellation is still propagated.
 */
internal suspend fun runStockSafely(onError: (Throwable) -> Unit, block: suspend () -> Unit) {
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        onError(e)
    }
}

/** Epoch millis of an ISO local timestamp in [zone]; null if it cannot be parsed. */
internal fun entryTimestampMillis(timestampIso: String?, zone: ZoneId = ZoneId.systemDefault()): Long? =
    parseTimestampOrNull(timestampIso)?.atZone(zone)?.toInstant()?.toEpochMilli()
