package com.d4vram.pillmate2.data.demo

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.d4vram.pillmate2.R
import com.d4vram.pillmate2.data.MedicationRepository
import com.d4vram.pillmate2.data.clearDemoData
import com.d4vram.pillmate2.data.seedDemo
import com.d4vram.pillmate2.data.local.PillMateDatabase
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
    themeManager: ThemeManager
) {
    if (onboarding.isDemoSeeded.first()) return
    if (database.medicationDao().countMedications() > 0) return

    val names = DemoNames(
        ibuprofen = context.getString(R.string.demo_name_ibuprofen),
        paracetamol = context.getString(R.string.demo_name_paracetamol),
        omeprazole = context.getString(R.string.demo_name_omeprazole),
        loratadine = context.getString(R.string.demo_name_loratadine)
    )
    repository.seedDemo(DemoData.build(LocalDateTime.now(), names))
    themeManager.setQuickTakeMedication(0, "demo-ibu")
    themeManager.setQuickTakeMedication(1, "demo-par")
    onboarding.markDemoSeeded()
    QuickTakeWidget().updateAll(context.applicationContext)
}

/** Removes only the demo rows and empties the quick-take slots that point at them. */
suspend fun removeDemoData(
    context: Context,
    repository: MedicationRepository,
    themeManager: ThemeManager
) {
    repository.clearDemoData()
    themeManager.clearQuickTakeSlotsWithPrefix(DEMO_PREFIX)
    QuickTakeWidget().updateAll(context.applicationContext)
}
