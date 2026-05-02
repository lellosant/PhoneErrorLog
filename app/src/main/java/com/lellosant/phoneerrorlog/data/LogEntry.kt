package com.lellosant.phoneerrorlog.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "logs")
data class LogEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long,
    val eventType: String,
    val message: String,
    val voltage: Int? = null
) {
    companion object {
        const val TYPE_BATTERY_DROP = "BATTERY_DROP"
        const val TYPE_SHUTDOWN = "SHUTDOWN"
        const val TYPE_UNEXPECTED_SHUTDOWN = "UNEXPECTED_SHUTDOWN"
        const val TYPE_BOOT = "BOOT"
        const val TYPE_SERVICE_STARTED = "SERVICE_STARTED"
    }
}
