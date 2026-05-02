package com.lellosant.phoneerrorlog.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.lellosant.phoneerrorlog.data.AppDatabase
import com.lellosant.phoneerrorlog.data.LogEntry
import com.lellosant.phoneerrorlog.service.BatteryMonitorService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SystemEventReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()
        val database = AppDatabase.getDatabase(context)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    Intent.ACTION_SHUTDOWN -> {
                        database.logDao().insertLog(
                            LogEntry(
                                timestamp = System.currentTimeMillis(),
                                eventType = LogEntry.TYPE_SHUTDOWN,
                                message = "Il dispositivo si sta spegnendo normalmente."
                            )
                        )
                    }
                    Intent.ACTION_BOOT_COMPLETED -> {
                        // Check for unexpected shutdown
                        val lastLog = database.logDao().getLastLog()
                        val isUnexpected = lastLog != null && lastLog.eventType != LogEntry.TYPE_SHUTDOWN

                        if (isUnexpected) {
                            database.logDao().insertLog(
                                LogEntry(
                                    timestamp = System.currentTimeMillis() - 1, // Ensure it appears before the BOOT log
                                    eventType = LogEntry.TYPE_UNEXPECTED_SHUTDOWN,
                                    message = "Il dispositivo è stato riavviato in seguito a uno spegnimento anomalo o interruzione di corrente."
                                )
                            )
                        }

                        // Log boot
                        database.logDao().insertLog(
                            LogEntry(
                                timestamp = System.currentTimeMillis(),
                                eventType = LogEntry.TYPE_BOOT,
                                message = "Il dispositivo si è avviato correttamente."
                            )
                        )

                        // Start the background service
                        val serviceIntent = Intent(context, BatteryMonitorService::class.java)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            context.startForegroundService(serviceIntent)
                        } else {
                            context.startService(serviceIntent)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
