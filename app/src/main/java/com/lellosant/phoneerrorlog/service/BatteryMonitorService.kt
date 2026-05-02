package com.lellosant.phoneerrorlog.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.lellosant.phoneerrorlog.data.AppDatabase
import com.lellosant.phoneerrorlog.data.LogEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class BatteryMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var database: AppDatabase

    private var previousVoltage = -1
    private var lastLogTime = 0L

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                val voltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)
                if (voltage != -1) {
                    checkBatteryVoltage(voltage)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getDatabase(this)
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())
        
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        
        serviceScope.launch {
            database.logDao().insertLog(
                LogEntry(
                    timestamp = System.currentTimeMillis(),
                    eventType = LogEntry.TYPE_SERVICE_STARTED,
                    message = "Battery monitor service started"
                )
            )
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(batteryReceiver)
        } catch (e: Exception) {
            // Receiver might not be registered
        }
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null // We don't provide binding
    }

    private fun checkBatteryVoltage(currentVoltage: Int) {
        val currentTime = System.currentTimeMillis()
        
        // Prevent spamming logs (max 1 log every 5 seconds for drops)
        if (currentTime - lastLogTime < 5000) {
            previousVoltage = currentVoltage
            return
        }

        var shouldLog = false
        var message = ""

        if (currentVoltage < 3000) {
            shouldLog = true
            message = "Tensione della batteria critica: $currentVoltage mV (Sotto i 3V)"
        } else if (previousVoltage != -1 && (previousVoltage - currentVoltage) >= 200) {
            // Sudden drop of 200mV+
            shouldLog = true
            message = "Caduta improvvisa di tensione: da $previousVoltage mV a $currentVoltage mV"
        }

        if (shouldLog) {
            lastLogTime = currentTime
            serviceScope.launch {
                database.logDao().insertLog(
                    LogEntry(
                        timestamp = currentTime,
                        eventType = LogEntry.TYPE_BATTERY_DROP,
                        message = message,
                        voltage = currentVoltage
                    )
                )
            }
        }

        previousVoltage = currentVoltage
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Monitoraggio Batteria",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Mantiene attivo il monitoraggio dei crolli di tensione"
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("PhoneErrorLog Attivo")
            .setContentText("Monitoraggio della tensione in corso...")
            // We'll add an icon later in res/drawable, for now we use a default android icon
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "BatteryMonitorChannel"
        private const val NOTIFICATION_ID = 1
    }
}
