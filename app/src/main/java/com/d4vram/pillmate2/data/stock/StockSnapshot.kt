package com.d4vram.pillmate2.data.stock

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Stock as stored in the backup ZIP (`stock.json`). Optional: old versions ignore it. */
@Serializable
data class StockSnapshot(
    val version: Int = 1,
    val enabled: Boolean,
    val items: Map<String, StockSnapshotItem>,
    /** Medication ids whose ± steps by 1 («Contar decimales» unchecked). Omitted when empty. */
    val wholeUnits: Set<String> = emptySet()
)

@Serializable
data class StockSnapshotItem(val units: Double, val threshold: Double)

object StockSnapshotCodec {
    const val FILENAME = "stock.json"

    private val json = Json { ignoreUnknownKeys = true }

    fun encode(s: StockSnapshot): String = json.encodeToString(StockSnapshot.serializer(), s)

    /** Returns null for corrupt or unreadable content: the import must go on without stock. */
    fun decode(json: String): StockSnapshot? = try {
        this.json.decodeFromString(StockSnapshot.serializer(), json)
    } catch (e: Exception) {
        null
    }
}

fun StockSnapshot.filterTo(ids: Set<String>): StockSnapshot =
    copy(items = items.filterKeys { it in ids }, wholeUnits = wholeUnits.filter { it in ids }.toSet())

fun StockSnapshot.isEmpty(): Boolean = !enabled && items.isEmpty() && wholeUnits.isEmpty()
