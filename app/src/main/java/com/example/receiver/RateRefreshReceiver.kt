package com.example.receiver

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.local.PreferencesManager
import com.example.data.repository.CurrencyRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class RateRefreshReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_PERIODIC_REFRESH = "com.aistudio.hermescx.ACTION_PERIODIC_REFRESH"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesManager(context)
                if (prefs.getCadenceMinutes() != PreferencesManager.CADENCE_DAILY) {
                    CadenceScheduler.cancelSchedule(context)
                    return@launch
                }
                Log.d("RateRefreshReceiver", "Daily refresh alarm triggered")
                val repository = CurrencyRepository(context)
                val lastRefresh = repository.getMostRecentRefreshTimestamp()
                if (PreferencesManager.hasRefreshCooldownElapsed(lastRefresh)) {
                    repository.syncRates()
                }

                // Reschedule next daily check 24 hours after the most recent refresh
                CadenceScheduler.scheduleRefresh(context)
            } catch (e: Exception) {
                Log.e("RateRefreshReceiver", "Periodic refresh failed: ${e.message}")
            } finally {
                pendingResult.finish()
            }
        }
    }
}

object CadenceScheduler {
    fun scheduleRefresh(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val prefs = PreferencesManager(context)
        val cadenceMinutes = prefs.getCadenceMinutes()

        val intent = Intent(context, RateRefreshReceiver::class.java).apply {
            action = RateRefreshReceiver.ACTION_PERIODIC_REFRESH
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            2001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (cadenceMinutes != PreferencesManager.CADENCE_DAILY) {
            // "On app launch" mode -> cancel any scheduled background alarms
            alarmManager.cancel(pendingIntent)
            return
        }

        val now = System.currentTimeMillis()
        val lastSync = prefs.getLastSyncTime()
        val nextEligibleMillis = if (lastSync > 0L) {
            lastSync + PreferencesManager.MIN_REFRESH_INTERVAL_MILLIS + 1_000L
        } else {
            now + PreferencesManager.MIN_REFRESH_INTERVAL_MILLIS
        }
        val triggerAtMillis = maxOf(now + 60_000L, nextEligibleMillis)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            Log.w("CadenceScheduler", "Cannot schedule alarm: ${e.message}")
        }
    }

    fun cancelSchedule(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, RateRefreshReceiver::class.java).apply {
            action = RateRefreshReceiver.ACTION_PERIODIC_REFRESH
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            2001,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
        }
    }
}
