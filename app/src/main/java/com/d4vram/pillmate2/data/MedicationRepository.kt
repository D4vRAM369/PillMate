package com.d4vram.pillmate2.data

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.d4vram.pillmate2.data.demo.DEMO_PREFIX
import com.d4vram.pillmate2.data.demo.DemoSet
import com.d4vram.pillmate2.data.stock.StockStore
import com.d4vram.pillmate2.data.stock.entryTimestampMillis
import com.d4vram.pillmate2.data.stock.runStockSafely
import com.d4vram.pillmate2.notifications.NotificationHelper
import kotlinx.coroutines.flow.first
import com.d4vram.pillmate2.data.local.HistoryDao
import com.d4vram.pillmate2.data.local.HistoryEntryEntity
import com.d4vram.pillmate2.data.local.MedicationDao
import com.d4vram.pillmate2.data.local.MedicationEntity
import com.d4vram.pillmate2.data.local.PillMateDatabase
import com.d4vram.pillmate2.data.local.parseTimestampOrNull
import com.d4vram.pillmate2.data.local.toDomain
import com.d4vram.pillmate2.model.HistoryEntry
import com.d4vram.pillmate2.model.withoutArchived
import com.d4vram.pillmate2.model.Medication
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.d4vram.pillmate2.model.SortMode

class MedicationRepository(
    private val database: PillMateDatabase,
    private val medicationDao: MedicationDao,
    private val historyDao: HistoryDao,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val stockStore: StockStore? = null
) {

    private val historyFlow = historyDao.observeHistory()

    private val medicationsFlow = medicationDao.observeMedications()
        .combine(historyFlow) { medicationEntities, historyEntities ->
            val latestTimestampByMedication = mutableMapOf<String, LocalDateTime>()
            historyEntities.forEach { entry ->
                val timestamp = parseTimestampOrNull(entry.timestampIso) ?: return@forEach
                val key = entry.medicationId.takeIf { it.isNotBlank() } ?: entry.medicationName
                val current = latestTimestampByMedication[key]
                if (current == null || timestamp.isAfter(current)) {
                    latestTimestampByMedication[key] = timestamp
                }
            }

            medicationEntities.map { entity ->
                val lastTakenTimestamp = latestTimestampByMedication[entity.id]
                    ?: latestTimestampByMedication[entity.name]
                entity.toDomain(lastTakenTimestamp)
            }
        }

    fun calculateTakenCount(medicationId: String, medicationName: String, period: com.d4vram.pillmate2.ui.theme.ChipCountPeriod): Int {
        val history = historyEntries.value
        val today = LocalDate.now()

        return when (period) {
            com.d4vram.pillmate2.ui.theme.ChipCountPeriod.Daily -> {
                history
                    .count { (it.medicationId == medicationId || it.medicationName == medicationName) &&
                              it.timestamp.toLocalDate() == today }
            }
            com.d4vram.pillmate2.ui.theme.ChipCountPeriod.Weekly -> {
                history
                    .count {
                        val daysDiff = ChronoUnit.DAYS.between(it.timestamp.toLocalDate(), today)
                        (it.medicationId == medicationId || it.medicationName == medicationName) &&
                        daysDiff in 0..6
                    }
            }
            com.d4vram.pillmate2.ui.theme.ChipCountPeriod.Monthly -> {
                val firstDayOfMonth = today.withDayOfMonth(1)
                history
                    .count {
                        (it.medicationId == medicationId || it.medicationName == medicationName) &&
                        !it.timestamp.toLocalDate().isBefore(firstDayOfMonth)
                    }
            }
            com.d4vram.pillmate2.ui.theme.ChipCountPeriod.Total -> {
                history
                    .count { it.medicationId == medicationId || it.medicationName == medicationName }
            }
            com.d4vram.pillmate2.ui.theme.ChipCountPeriod.Hidden -> 0
        }
    }

    /**
     * Medicamentos más tomados en una ventana reciente, ordenados por número
     * de tomas descendente. Alimenta el panel de toma rápida de la notificación
     * persistente. Lectura síncrona de los StateFlow actuales para poder
     * llamarse desde contexto de fondo (builder de notificación).
     */
    fun topTakenMedications(limit: Int = 5, withinDays: Int = 30): List<Medication> {
        val today = LocalDate.now()
        val countByMedicationId = historyEntries.value
            .filter { ChronoUnit.DAYS.between(it.timestamp.toLocalDate(), today) in 0 until withinDays.toLong() }
            .groupingBy { it.medicationId }
            .eachCount()
        return medications.value
            .filter { (countByMedicationId[it.id] ?: 0) > 0 }
            .sortedByDescending { countByMedicationId[it.id] ?: 0 }
            .take(limit)
    }

    val medications: StateFlow<List<Medication>> = medicationsFlow.stateIn(
        scope,
        SharingStarted.Eagerly,
        emptyList()
    )

    private val historyWithMedicationsFlow = historyFlow
        .combine(medicationDao.observeMedications()) { historyEntities, medicationEntities ->
            val doseFallback = medicationEntities.associateBy { it.name }
            historyEntities.map { it.toDomain(doseFallback) }
        }

    val historyEntries: StateFlow<List<HistoryEntry>> = historyWithMedicationsFlow
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    fun getHistoryForMedication(medicationId: String): Flow<List<HistoryEntry>> {
        return historyDao.observeHistoryForMedication(medicationId)
            .combine(medicationDao.observeMedications()) { historyEntities, medicationEntities ->
                val doseFallback = medicationEntities.associateBy { it.name }
                historyEntities.map { it.toDomain(doseFallback) }
            }
    }

    val stats: StateFlow<Stats> = combine(historyEntries, medicationsFlow) { history, medications ->
        calculateStats(history.withoutArchived(medications), medications.filterNot { it.archived })
    }.stateIn(scope, SharingStarted.Eagerly, Stats(0, 0, 0))

    data class Stats(
        val takenToday: Int = 0,
        val takenThisWeek: Int = 0,
        val adherencePercentage: Int = 0,
        val dailyAverage: Float = 0f
    )

    /**
     * Registra una toma de medicamento.
     * @param medicationId ID del medicamento
     * @param quantity Cantidad de unidades tomadas
     * @param customTimestamp Timestamp personalizado (null = ahora)
     */
    fun takeMedication(
        medicationId: String,
        quantity: Double = 1.0,
        customTimestamp: LocalDateTime? = null
    ) {
        scope.launch {
            recordMedicationTaken(medicationId, quantity, customTimestamp)
        }
    }

    suspend fun recordMedicationTaken(
        medicationId: String,
        quantity: Double = 1.0,
        customTimestamp: LocalDateTime? = null
    ): String? {
        val entryId = database.withTransaction {
            val medication = medicationDao.getMedicationById(medicationId) ?: return@withTransaction null
            val entryId = UUID.randomUUID().toString()
            require(quantity.isFinite() && quantity > 0.0) { "Quantity must be finite and positive" }
            val safeQuantity = quantity
            val now = (customTimestamp ?: LocalDateTime.now()).withSecond(0).withNano(0)
            val updated = medication.copy(
                takenToday = medication.takenToday + safeQuantity,
                lastTaken = now.toString()
            )
            medicationDao.upsertMedication(updated)

            historyDao.insert(
                HistoryEntryEntity(
                    id = entryId,
                    medicationId = medication.id,
                    medicationName = updated.name,
                    time = formatTime(now),
                    date = formatDate(now),
                    colorArgb = updated.colorArgb,
                    emoji = updated.emoji,
                    quantity = safeQuantity,
                    notes = "",
                    timestampIso = now.toString(),
                    dose = updated.dose
                )
            )
            entryId
        }
        if (entryId != null) subtractStock(medicationId, quantity)
        return entryId
    }

    /** Stock is secondary: runs after the commit and never fails the dose. */
    private suspend fun subtractStock(medicationId: String, quantity: Double) {
        val store = stockStore ?: return
        if (!quantity.isFinite() || quantity <= 0.0) return
        runStockSafely({ android.util.Log.e("MedicationRepository", "Stock update failed", it) }) {
            val result = store.onDoseTaken(medicationId, quantity) ?: return@runStockSafely
            if (result.second && store.enabled.first()) {
                val name = medicationDao.getMedicationById(medicationId)?.name ?: return@runStockSafely
                NotificationHelper.showLowStockNotification(
                    store.appContext, medicationId, name, result.first.units
                )
            }
        }
    }

    /** Gives stock back for a removed entry; skipped when the timestamp cannot be parsed. */
    private suspend fun restoreStock(entry: HistoryEntryEntity) {
        val store = stockStore ?: return
        val ms = entryTimestampMillis(entry.timestampIso) ?: return
        runStockSafely({ android.util.Log.e("MedicationRepository", "Stock restore failed", it) }) {
            store.onDoseRemoved(entry.medicationId, entry.quantity, ms)
        }
    }

    private suspend fun stockCall(block: suspend (StockStore) -> Unit) {
        val store = stockStore ?: return
        runStockSafely({ android.util.Log.e("MedicationRepository", "Stock update failed", it) }) { block(store) }
    }

    /** Deletes exactly the confirmed entry; retrying an undo is a no-op. */
    suspend fun undoMedicationTaken(entryId: String): Boolean {
        val entry = database.withTransaction { undoInTransaction(entryId) } ?: return false
        restoreStock(entry)
        return true
    }

    private suspend fun undoInTransaction(entryId: String): HistoryEntryEntity? {
        val entry = historyDao.getById(entryId) ?: return null
        historyDao.deleteById(entryId)
        val medication = medicationDao.getMedicationById(entry.medicationId)
        if (medication != null) {
            val latest = historyDao.getAllHistory()
                .filter {
                    it.medicationId == medication.id ||
                        (it.medicationId.isBlank() && it.medicationName == medication.name)
                }
                .mapNotNull { parseTimestampOrNull(it.timestampIso) }
                .maxOrNull()
            medicationDao.upsertMedication(medication.copy(
                // This legacy field stores cumulative quantity (CSV: totalTaken).
                takenToday = (medication.takenToday - entry.quantity).coerceAtLeast(0.0),
                lastTaken = latest?.toString()
            ))
        }
        return entry
    }

    fun addMedication(medication: Medication) {
        scope.launch {
            val order = medicationDao.getMaxSortOrder() + 1
            val createdTimestamp = if (medication.createdAt == 0L) {
                System.currentTimeMillis()
            } else {
                medication.createdAt
            }
            medicationDao.upsertMedication(
                medication.copy(
                    sortOrder = order,
                    createdAt = createdTimestamp
                ).toEntity()
            )
        }
    }

    fun updateMedication(medication: Medication) {
        scope.launch {
            val current = medicationDao.getMedicationById(medication.id) ?: return@launch
            val updated = current.copy(
                name = medication.name,
                dose = medication.dose,
                type = medication.type,
                colorArgb = medication.color.toArgb(),
                emoji = medication.emoji,
                dailyGoal = medication.dailyGoal,
                photoPath = medication.photoPath,
                usePhotoInstead = medication.usePhotoInstead,
                parentMedicationId = medication.parentMedicationId
            )
            medicationDao.upsertMedication(updated)
        }
    }

    /** Archivar no borra nada: solo oculta el medicamento de las pantallas de toma. */
    suspend fun setArchived(medicationId: String, archived: Boolean) {
        medicationDao.setArchived(medicationId, archived)
    }

    fun deleteMedication(medicationId: String) {
        scope.launch {
            medicationDao.deleteById(medicationId)
            stockCall { it.remove(medicationId) }
        }
    }

    fun getMedicationById(medicationId: String): Medication? {
        return medications.value.find { it.id == medicationId }
    }

    fun reorderMedications(fromIndex: Int, toIndex: Int) {
        scope.launch {
            // Los índices vienen de la lista visible, que no incluye archivados.
            val (archived, active) = medications.value.partition { it.archived }
            val current = active.toMutableList()
            if (fromIndex !in current.indices || toIndex !in current.indices) return@launch
            val item = current.removeAt(fromIndex)
            current.add(toIndex, item)

            val reordered = (current + archived).mapIndexed { index, medication ->
                medication.copy(sortOrder = index).toEntity()
            }
            medicationDao.upsertMedications(reordered)
        }
    }

    internal suspend fun seedDemoInternal(set: DemoSet) = database.withTransaction {
        medicationDao.upsertMedications(set.medications)
        historyDao.insertAll(set.history)
    }

    internal suspend fun clearDemoDataInternal() = database.withTransaction {
        historyDao.deleteByMedicationIdPrefix(DEMO_PREFIX)
        medicationDao.deleteByIdPrefix(DEMO_PREFIX)
    }.also { stockCall { it.removeWithPrefix(DEMO_PREFIX) } }

    fun clearAllData() {
        scope.launch {
            medicationDao.clear()
            historyDao.clear()
            stockCall { it.clear() }
        }
    }

    fun updateHistoryNotes(entryId: String, notes: String, audioNoteUri: String? = null) {
        scope.launch {
            historyDao.updateNotes(entryId, notes)
            audioNoteUri?.let { uri ->
                historyDao.updateAudioNoteUri(entryId, uri)
            }
        }
    }

    fun deleteHistoryNotes(entryId: String) {
        scope.launch {
            historyDao.updateNotes(entryId, "")
        }
    }

    fun deleteHistoryEntry(entryId: String) {
        scope.launch {
            val entry = database.withTransaction {
                val e = historyDao.getById(entryId) ?: return@withTransaction null
                historyDao.deleteById(entryId)
                e
            }
            if (entry != null) restoreStock(entry)
        }
    }

    /**
     * Guarda un medicamento (nuevo o editado) gestionando la lógica de familias.
     * Si el medicamento que se guarda tiene mayor dosis que su supuesto padre,
     * este se convierte en el nuevo padre y reorganiza la familia.
     */
    fun saveMedicationWithSmartFamilyLogic(
        medication: Medication,
        intendedParentId: String?
    ) {
        scope.launch {
            // Preparar el medicamento (asignar fecha y orden si es nuevo)
            val medToSave = if (medicationDao.getMedicationById(medication.id) == null) {
                val order = medicationDao.getMaxSortOrder() + 1
                val createdTimestamp = if (medication.createdAt == 0L) System.currentTimeMillis() else medication.createdAt
                medication.copy(sortOrder = order, createdAt = createdTimestamp)
            } else {
                medication
            }

            // Si no hay intención de vincular, guardar normal
            if (intendedParentId == null) {
                // Si tenía padre antes y ahora no (romper vínculo), guardar como independiente
                if (medToSave.parentMedicationId != null) {
                     medicationDao.upsertMedication(medToSave.copy(parentMedicationId = null).toEntity())
                } else {
                     medicationDao.upsertMedication(medToSave.toEntity())
                }
                return@launch
            }

            val intendedParent = medicationDao.getMedicationById(intendedParentId)?.toDomain() ?: return@launch
            
            // Extraer dosis
            val newMedDose = extractNumericDose(medToSave.dose)
            val parentDose = extractNumericDose(intendedParent.dose)

            if (newMedDose > parentDose) {
                // CASO: El nuevo medicamento es el mayor (Nuevo Padre)
                // 1. El nuevo medicamento se guarda sin padre (es la cabeza de familia)
                val newParent = medToSave.copy(parentMedicationId = null)
                medicationDao.upsertMedication(newParent.toEntity())

                // 2. El antiguo padre ahora es hijo del nuevo
                val oldParentAsChild = intendedParent.copy(parentMedicationId = newParent.id)
                medicationDao.upsertMedication(oldParentAsChild.toEntity())

                // 3. Todos los hermanos (hijos del antiguo padre) se mueven al nuevo padre
                val siblings = medicationDao.getAllMedications().filter { it.parentMedicationId == intendedParent.id }
                siblings.forEach { sibling ->
                    // Evitar auto-referencia si estamos editando uno de los hijos
                    if (sibling.id != newParent.id) {
                         medicationDao.upsertMedication(sibling.copy(parentMedicationId = newParent.id))
                    }
                }
            } else {
                // CASO: El nuevo medicamento es menor o igual (Hijo normal)
                // Simplemente guardar apuntando al padre
                val child = medToSave.copy(parentMedicationId = intendedParent.id)
                medicationDao.upsertMedication(child.toEntity())
            }
        }
    }

    private fun extractNumericDose(dose: String): Float {
        val regex = Regex("([0-9]+[.,]?[0-9]*)")
        val match = regex.find(dose)
        return match?.groupValues?.get(1)?.replace(",", ".")?.toFloatOrNull() ?: 0f
    }

    fun updateHistoryTimestamp(entryId: String, newDateTime: LocalDateTime) {
        scope.launch {
            val formattedTime = formatTime(newDateTime)
            val formattedDate = formatDate(newDateTime)
            historyDao.updateTimestamp(
                id = entryId,
                time = formattedTime,
                date = formattedDate,
                timestampIso = newDateTime.toString()
            )
        }
    }

    fun getMedicationFamily(medicationId: String): List<Medication> {
        val allMedications = medications.value
        val medication = allMedications.find { it.id == medicationId } ?: return emptyList()
        
        val parentId = medication.parentMedicationId ?: medication.id
        
        return allMedications.filter { it.id == parentId || it.parentMedicationId == parentId }
            .sortedBy { 
                // Intentar ordenar por dosis numérica si es posible
                it.dose.filter { c -> c.isDigit() || c == '.' }.toFloatOrNull() ?: 0f
            }
    }

    suspend fun getMedicationsSnapshot(): List<Medication> {
        return medicationDao.getAllMedications().map { it.toDomain() }
    }

    suspend fun getHistorySnapshot(): List<HistoryEntry> {
        return historyDao.getAllHistory().map { it.toDomain() }
    }

    suspend fun getHistoryBetween(startEpochDay: Long, endEpochDay: Long): List<HistoryEntry> {
        val startIso = LocalDate.ofEpochDay(startEpochDay).atStartOfDay().toString()
        val endIso = LocalDate.ofEpochDay(endEpochDay).atTime(23, 59, 59).toString()
        val doseFallback = medicationDao.getAllMedications().associateBy { it.name }
        return historyDao.getHistoryBetween(startIso, endIso).map { it.toDomain(doseFallback) }
    }

    // Estadísticas, gráficas y exportaciones de informe: sin medicamentos archivados.
    // Los backups y el CSV de datos siguen usando los snapshots completos para poder restaurar todo.
    suspend fun getActiveMedicationsSnapshot(): List<Medication> =
        getMedicationsSnapshot().filterNot { it.archived }

    suspend fun getActiveHistorySnapshot(): List<HistoryEntry> =
        getHistorySnapshot().withoutArchived(getMedicationsSnapshot())

    suspend fun getActiveHistoryBetween(startEpochDay: Long, endEpochDay: Long): List<HistoryEntry> =
        getHistoryBetween(startEpochDay, endEpochDay).withoutArchived(getMedicationsSnapshot())

    suspend fun replaceAllData(
        medications: List<Medication>,
        history: List<HistoryEntry>
    ) {
        database.withTransaction {
            medicationDao.clear()
            historyDao.clear()
            if (medications.isNotEmpty()) {
                val ordered = medications.mapIndexed { index, medication ->
                    medication.copy(sortOrder = index).toEntity()
                }
                medicationDao.upsertMedications(ordered)
            }
            if (history.isNotEmpty()) {
                historyDao.insertAll(history.map { it.toEntity() })
            }
        }
    }

    fun applySorting(medications: List<Medication>, sortMode: SortMode): List<Medication> {
        return when (sortMode) {
            SortMode.MANUAL -> {
                medications.sortedBy { it.sortOrder }
            }
            SortMode.LAST_TAKEN -> {
                medications.sortedWith(
                    compareByDescending<Medication> { it.lastTakenTimestamp ?: 0L }
                        .thenBy { it.name }
                )
            }
            SortMode.MOST_USED_WEEK -> {
                val oneWeekAgo = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000L)
                val recentHistory = historyEntries.value.filter { entry ->
                    entry.timestamp.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() >= oneWeekAgo
                }
                medications.sortedWith(
                    compareByDescending<Medication> { medication ->
                        recentHistory.count { entry ->
                            entry.medicationId == medication.id || entry.medicationName == medication.name
                        }
                    }.thenBy { it.name }
                )
            }
            SortMode.ALPHABETICAL -> {
                medications.sortedBy { it.name.lowercase() }
            }
            SortMode.CREATION_ORDER -> {
                medications.sortedWith(
                    compareBy<Medication> { it.createdAt }
                        .thenBy { it.name }
                )
            }
        }
    }

    private fun calculateStats(history: List<HistoryEntry>, medications: List<Medication>): Stats {
        val today = LocalDate.now()
        val takenToday = history
            .count { it.timestamp.toLocalDate() == today }

        val takenThisWeek = history
            .count {
                val daysDiff = ChronoUnit.DAYS.between(it.timestamp.toLocalDate(), today)
                daysDiff in 0..6
            }

        // Adherencia removida: esta app es puramente tracking sin metas

        val dailyAverage = (takenThisWeek.toFloat() / 7f).let {
            kotlin.math.round(it * 10) / 10f
        }

        return Stats(
            takenToday = takenToday,
            takenThisWeek = takenThisWeek,
            adherencePercentage = 0, // Campo deprecado, no se usa
            dailyAverage = dailyAverage
        )
    }

    fun getMostTakenMedications(): Flow<List<Pair<Medication, Int>>> {
        return combine(historyEntries, medicationsFlow) { history, medications ->
            val medicationCounts = history
                .groupingBy { it.medicationId }
                .eachCount()
            
            medications
                .map { med -> med to (medicationCounts[med.id] ?: 0) }
                .sortedByDescending { it.second }
                .take(5)
        }
    }

    private fun List<String>.toScheduleDaysString(): String =
        joinToString(separator = ",") { it.trim().uppercase() }

    private fun Medication.toEntity(): MedicationEntity = MedicationEntity(
        id = id,
        name = name,
        dose = dose,
        type = type,
        colorArgb = color.toArgb(),
        emoji = emoji,
        takenToday = takenToday,
        dailyGoal = dailyGoal,
        lastTaken = lastTaken,
        sortOrder = sortOrder,
        scheduleTime = scheduleTime,
        scheduleDays = scheduleDays.toScheduleDaysString(),
        reminderEnabled = reminderEnabled,
        createdAt = createdAt,
        photoPath = photoPath,
        usePhotoInstead = usePhotoInstead,
        parentMedicationId = parentMedicationId,
        archived = archived
    )

    private fun HistoryEntryEntity.toDomain(
        doseFallback: Map<String, MedicationEntity> = emptyMap()
    ): HistoryEntry {
        val parsedTimestamp = runCatching { LocalDateTime.parse(timestampIso) }
            .getOrElse { LocalDateTime.now() }

        return HistoryEntry(
            id = id,
            medicationId = medicationId,
            medicationName = medicationName,
            time = formatTime(parsedTimestamp),
            date = formatDate(parsedTimestamp),
            color = Color(colorArgb),
            emoji = emoji,
            quantity = quantity,
            notes = notes,
            timestamp = parsedTimestamp,
            dose = dose ?: doseFallback[medicationName]?.dose,
            audioNoteUri = audioNoteUri
        )
    }

    private fun HistoryEntry.toEntity(): HistoryEntryEntity = HistoryEntryEntity(
        id = id,
        medicationId = medicationId,
        medicationName = medicationName,
        time = time,
        date = date,
        colorArgb = color.toArgb(),
        emoji = emoji,
        quantity = quantity,
        notes = notes,
        timestampIso = timestamp.toString(),
        dose = dose,
        audioNoteUri = audioNoteUri
    )
}

internal fun formatDate(dateTime: LocalDateTime, now: LocalDateTime = LocalDateTime.now()): String {
    val yesterday = now.minusDays(1)
    return when {
        dateTime.toLocalDate() == now.toLocalDate() -> "Hoy"
        dateTime.toLocalDate() == yesterday.toLocalDate() -> "Ayer"
        else -> dateTime.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
    }
}

internal fun formatTime(dateTime: LocalDateTime): String =
    dateTime.format(DateTimeFormatter.ofPattern("HH:mm"))

/** Inserts the simulated demo set (ids prefixed with [DEMO_PREFIX]) in one transaction. */
suspend fun MedicationRepository.seedDemo(set: DemoSet) = seedDemoInternal(set)

/** Removes only rows whose id starts with [DEMO_PREFIX]; legacy and real rows stay. */
suspend fun MedicationRepository.clearDemoData() = clearDemoDataInternal()
