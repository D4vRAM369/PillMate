package com.d4vram.pillmate2.data.stock

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.stockDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "stock_preferences"
)

/**
 * Optional stock, kept in its own DataStore (never in Room, never in CSV) so it cannot
 * affect database migrations or imports/exports between versions.
 */
class StockStore(context: Context) {

    /** Application context, so non-UI code (the repository) can post the low-stock notification. */
    val appContext: Context = context.applicationContext

    private val dataStore = appContext.stockDataStore

    private companion object {
        val ENABLED = booleanPreferencesKey("stock_enabled")
        // No empieza por "stock_": idsIn() no lo confunde con un medicamento
        val WHOLE_UNITS = stringSetPreferencesKey("dose_whole_units")
        const val P_THRESHOLD = "stock_threshold_"
        const val P_WARNED = "stock_warned_"
        const val P_SET_AT = "stock_set_at_"
        const val P_UNITS = "stock_"

        fun units(id: String) = doublePreferencesKey("$P_UNITS$id")
        fun threshold(id: String) = doublePreferencesKey("$P_THRESHOLD$id")
        fun warned(id: String) = booleanPreferencesKey("$P_WARNED$id")
        fun setAt(id: String) = longPreferencesKey("$P_SET_AT$id")

        fun readItem(prefs: Preferences, id: String): StockItem? {
            val u = prefs[units(id)] ?: return null
            return StockItem(
                units = u,
                threshold = prefs[threshold(id)] ?: 5.0,
                warned = prefs[warned(id)] ?: false,
                setAtMs = prefs[setAt(id)] ?: 0L
            )
        }

        fun writeItem(prefs: androidx.datastore.preferences.core.MutablePreferences, id: String, item: StockItem) {
            prefs[units(id)] = item.units
            prefs[threshold(id)] = item.threshold
            prefs[warned(id)] = item.warned
            prefs[setAt(id)] = item.setAtMs
        }

        fun removeItem(prefs: androidx.datastore.preferences.core.MutablePreferences, id: String) {
            prefs.remove(units(id))
            prefs.remove(threshold(id))
            prefs.remove(warned(id))
            prefs.remove(setAt(id))
        }

        /** Medication ids that have a `stock_<id>` units key. */
        fun idsIn(prefs: Preferences): List<String> = prefs.asMap().keys
            .map { it.name }
            .filter {
                it.startsWith(P_UNITS) && it != ENABLED.name &&
                    !it.startsWith(P_THRESHOLD) && !it.startsWith(P_WARNED) && !it.startsWith(P_SET_AT)
            }
            .map { it.removePrefix(P_UNITS) }
    }

    val enabled: Flow<Boolean> = dataStore.data.map { it[ENABLED] ?: false }

    suspend fun setEnabled(value: Boolean) {
        dataStore.edit { it[ENABLED] = value }
    }

    /** Ids with «Contar decimales» unchecked: their ± steps by 1 instead of 0,25. */
    val wholeUnitIds: Flow<Set<String>> = dataStore.data.map { it[WHOLE_UNITS] ?: emptySet() }

    suspend fun setCountDecimals(medicationId: String, count: Boolean) {
        dataStore.edit { prefs ->
            val current = prefs[WHOLE_UNITS] ?: emptySet()
            prefs[WHOLE_UNITS] = if (count) current - medicationId else current + medicationId
        }
    }

    val items: Flow<Map<String, StockItem>> = dataStore.data.map { prefs ->
        idsIn(prefs).mapNotNull { id -> readItem(prefs, id)?.let { id to it } }.toMap()
    }

    /** Sets the stock of [medicationId]; a null [units] removes it. */
    suspend fun setStock(medicationId: String, units: Double?, threshold: Double) {
        dataStore.edit { prefs ->
            if (units == null) {
                removeItem(prefs, medicationId)
            } else {
                writeItem(prefs, medicationId, StockMath.set(units, threshold, System.currentTimeMillis()))
            }
        }
    }

    /** Returns null (and writes nothing) if [medicationId] has no stock. */
    suspend fun onDoseTaken(medicationId: String, quantity: Double): Pair<StockItem, Boolean>? {
        var result: Pair<StockItem, Boolean>? = null
        dataStore.edit { prefs ->
            val item = readItem(prefs, medicationId) ?: return@edit
            val r = StockMath.consume(item, quantity)
            writeItem(prefs, medicationId, r.first)
            result = r
        }
        return result
    }

    suspend fun onDoseRemoved(medicationId: String, quantity: Double, entryTimestampMs: Long) {
        dataStore.edit { prefs ->
            val item = readItem(prefs, medicationId) ?: return@edit
            writeItem(prefs, medicationId, StockMath.restore(item, quantity, entryTimestampMs))
        }
    }

    suspend fun remove(medicationId: String) {
        dataStore.edit { prefs ->
            removeItem(prefs, medicationId)
            prefs[WHOLE_UNITS] = (prefs[WHOLE_UNITS] ?: emptySet()) - medicationId
        }
    }

    suspend fun removeWithPrefix(prefix: String) {
        dataStore.edit { prefs ->
            idsIn(prefs).filter { it.startsWith(prefix) }.forEach { removeItem(prefs, it) }
            prefs[WHOLE_UNITS] = (prefs[WHOLE_UNITS] ?: emptySet()).filterNot { it.startsWith(prefix) }.toSet()
        }
    }

    /** Removes all stock items; keeps the on/off switch. */
    suspend fun clear() {
        dataStore.edit { prefs -> idsIn(prefs).forEach { removeItem(prefs, it) } }
    }

    /** Current stock and switch, for the backup ZIP. */
    suspend fun snapshot(): StockSnapshot {
        val prefs = dataStore.data.first()
        val items = idsIn(prefs).mapNotNull { id ->
            readItem(prefs, id)?.let { id to StockSnapshotItem(it.units, it.threshold) }
        }.toMap()
        return StockSnapshot(enabled = prefs[ENABLED] ?: false, items = items, wholeUnits = prefs[WHOLE_UNITS] ?: emptySet())
    }

    /** Like [snapshot] but never throws: stock is secondary, a backup must not fail because of it. */
    suspend fun snapshotOrNull(): StockSnapshot? = try {
        snapshot()
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        android.util.Log.w("StockStore", "Stock snapshot failed, exporting without stock", e)
        null
    }

    /** Replaces everything in one write. Null or empty leaves no items and the switch off. */
    suspend fun replaceAll(snapshot: StockSnapshot?) {
        val now = System.currentTimeMillis()
        dataStore.edit { prefs ->
            idsIn(prefs).forEach { removeItem(prefs, it) }
            prefs[ENABLED] = snapshot?.enabled ?: false
            // Sin stock.json (CSV o 2.0.2) se conserva la casilla: es preferencia, no dato perdido
            snapshot?.let { prefs[WHOLE_UNITS] = it.wholeUnits }
            snapshot?.items?.forEach { (id, item) ->
                writeItem(prefs, id, StockItem(units = item.units, threshold = item.threshold, warned = false, setAtMs = now))
            }
        }
    }
}
