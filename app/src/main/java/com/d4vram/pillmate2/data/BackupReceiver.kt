package com.d4vram.pillmate2.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.d4vram.pillmate2.data.local.PillMateDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BackupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val database = PillMateDatabase.getInstance(context)
                val repository = MedicationRepository(
                    database = database,
                    medicationDao = database.medicationDao(),
                    historyDao = database.historyDao()
                )
                val safManager = BackupSafManager(context.applicationContext, repository)
                val created = safManager.createAutoBackupToFolder()
                // Si no tocaba aún (alarma adelantada), refresh() la pone en su hora;
                // si tocaba y falló (carpeta sin permiso…), reintenta tras un intervalo.
                val failed = !created && BackupManager(context.applicationContext, repository)
                    .shouldCreateAutomaticBackup()
                BackupScheduler.refresh(context.applicationContext, retryAfterFailure = failed)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
