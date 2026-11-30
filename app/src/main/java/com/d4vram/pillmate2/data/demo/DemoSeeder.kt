package com.d4vram.pillmate2.data.demo

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.d4vram.pillmate2.R
import com.d4vram.pillmate2.data.MedicationRepository
import com.d4vram.pillmate2.data.clearDemoData
import com.d4vram.pillmate2.data.seedDemo
import com.d4vram.pillmate2.data.local.PillMateDatabase
import com.d4vram.pillmate2.data.stock.StockStore
import com.d4vram.pillmate2.ui.onboarding.OnboardingManager
import com.d4vram.pillmate2.ui.theme.ThemeManager
import com.d4vram.pillmate2.widget.QuickTakeWidget
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime

/**
 * Seeds the simulated demo set once per install, and only into an empty database,
 * so an install restored from a backup never gets demo rows mixed with real ones.
 */
suspend fun seedDemoIfNeeded(
    context: Context,
    repository: MedicationRepository,
    database: PillMateDatabase,
    onboarding: OnboardingManager,
    themeManager: ThemeManager,
    stockStore: StockStore
) {
    val ids = repository.getMedicationsSnapshot().map { it.id }
    val action = demoSeedAction(onboarding.isDemoSeeded.first(), ids)
    if (action == SeedAction.Skip) return

    if (action == SeedAction.Seed) {
        val names = DemoNames(
            ibuprofen = context.getString(R.string.demo_name_ibuprofen),
            paracetamol = context.getString(R.string.demo_name_paracetamol),
            omeprazole = context.getString(R.string.demo_name_omeprazole),
            loratadine = context.getString(R.string.demo_name_loratadine)
        )
        repository.seedDemo(DemoData.build(LocalDateTime.now(), names))
    }
    // Demo stock: on Seed always; on FinishOnly only if the earlier run did not get to it.
    try {
        val hasDemoStock = action == SeedAction.FinishOnly &&
            stockStore.items.first().containsKey(DEMO_IBUPROFEN_ID)
        if (!hasDemoStock) stockStore.setStock(DEMO_IBUPROFEN_ID, 12.0, 5.0)
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        android.util.Log.e("DemoSeeder", "Demo stock failed", e)
    }
    // FinishOnly: a previous run died after inserting rows; just complete slots and flag.
    themeManager.setQuickTakeMedication(0, DEMO_IBUPROFEN_ID)
    themeManager.setQuickTakeMedication(1, DEMO_PARACETAMOL_ID)
    onboarding.markDemoSeeded()
    runCatching { QuickTakeWidget().updateAll(context.applicationContext) }
}

/**
 * [removeDemoData] for one-tap buttons: a disk/DB failure is logged instead of crashing the app.
 * Returns false on failure, so the caller skips the «removed» message and the chip stays to retry.
 */
suspend fun removeDemoDataSafely(
    context: Context,
    repository: MedicationRepository,
    themeManager: ThemeManager
): Boolean = try {
    removeDemoData(context, repository, themeManager)
    true
} catch (e: kotlinx.coroutines.CancellationException) {
    throw e
} catch (e: Exception) {
    android.util.Log.e("DemoSeeder", "Demo removal failed", e)
    false
}

enum class SeedAction { Skip, Seed, FinishOnly }

/** Decides what the first-run seeding must do, given the flag and the existing medication ids. */
internal fun demoSeedAction(seeded: Boolean, ids: List<String>): SeedAction = when {
    seeded -> SeedAction.Skip
    ids.isEmpty() -> SeedAction.Seed
    ids.all { isDemoId(it) } -> SeedAction.FinishOnly
    else -> SeedAction.Skip
}

/** Removes only the demo rows and empties the quick-take slots that point at them. */
suspend fun removeDemoData(
    context: Context,
    repository: MedicationRepository,
    themeManager: ThemeManager
) {
    repository.clearDemoData()
    themeManager.clearQuickTakeSlotsWithPrefix(DEMO_PREFIX)
    runCatching { QuickTakeWidget().updateAll(context.applicationContext) }
}
