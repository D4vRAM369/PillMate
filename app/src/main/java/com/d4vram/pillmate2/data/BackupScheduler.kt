package com.d4vram.pillmate2.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import kotlinx.coroutines.flow.first

object BackupScheduler {
    private const val REQUEST_CODE = 64_204
    private const val HOUR_MS = 60L * 60L * 1000L
    private const val MIN_DELAY_MS = 60L * 1000L

    /**
     * Programa la alarma para cuando TOCA la siguiente copia: última copia + intervalo.
     * Antes se programaba "ahora + intervalo" en cada arranque de la app, así que abrirla
     * a diario empujaba la alarma 24 h hacia delante y nunca llegaba a sonar.
     *
     * @param retryAfterFailure true si la copia acaba de fallar: se reintenta tras un
     *        intervalo completo en vez de en 1 minuto (evita un bucle si falta la carpeta).
     */
    suspend fun refresh(context: Context, retryAfterFailure: Boolean = false) {
        val preferences = context.backupDataStore.data.first()
        val enabled = preferences[BackupPreferenceKeys.AUTO_BACKUP_ENABLED] ?: false
        if (!enabled) {
            cancel(context)
            return
        }
        val intervalMs = (preferences[BackupPreferenceKeys.AUTO_BACKUP_INTERVAL_HOURS]
            ?: BackupPreferenceKeys.DEFAULT_INTERVAL_HOURS).coerceAtLeast(1) * HOUR_MS
        val now = System.currentTimeMillis()
        val due = (preferences[BackupPreferenceKeys.LAST_BACKUP_TIMESTAMP] ?: 0L) + intervalMs
        val triggerAt = if (retryAfterFailure) now + intervalMs else maxOf(due, now + MIN_DELAY_MS)
        schedule(context, triggerAt)
    }

    private fun schedule(context: Context, triggerAt: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = pendingIntent(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent(context))
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, BackupReceiver::class.java)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
