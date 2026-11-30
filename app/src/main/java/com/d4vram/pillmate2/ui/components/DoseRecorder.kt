package com.d4vram.pillmate2.ui.components

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.glance.appwidget.updateAll
import com.d4vram.pillmate2.R
import com.d4vram.pillmate2.data.MedicationRepository
import com.d4vram.pillmate2.widget.QuickTakeWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/**
 * Registra una toma y ofrece «Deshacer» en [snackbar] sobre esa entrada concreta.
 * Lo usan Inicio y Medicamentos del estilo Clásico (Ritmo tiene el suyo en AstraHomeScreen).
 */
@Composable
fun rememberDoseRecorder(
    repository: MedicationRepository,
    snackbar: SnackbarHostState
): (String, Double, LocalDateTime?) -> Unit {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current.applicationContext
    suspend fun refreshWidget() = runCatching { QuickTakeWidget().updateAll(context) }

    return { id, quantity, timestamp ->
        scope.launch {
            val entryId = try {
                repository.recordMedicationTaken(id, quantity, timestamp)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                null
            }
            if (entryId == null) {
                snackbar.showSnackbar(context.getString(R.string.dose_error_save))
                return@launch
            }
            launch { refreshWidget() }
            val result = snackbar.showSnackbar(
                context.getString(R.string.dose_logged),
                context.getString(R.string.action_undo),
                duration = SnackbarDuration.Long
            )
            if (result != SnackbarResult.ActionPerformed) return@launch
            val undone = try {
                repository.undoMedicationTaken(entryId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                snackbar.showSnackbar(context.getString(R.string.dose_error_undo))
                return@launch
            }
            if (undone) {
                launch { refreshWidget() }
                snackbar.showSnackbar(context.getString(R.string.dose_undone))
            } else snackbar.showSnackbar(context.getString(R.string.dose_gone))
        }
    }
}
