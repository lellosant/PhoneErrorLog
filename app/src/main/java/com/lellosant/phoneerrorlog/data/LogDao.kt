package com.lellosant.phoneerrorlog.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LogDao {
    @Insert
    suspend fun insertLog(log: LogEntry)

    @Query("SELECT * FROM logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<LogEntry>>

    @Query("SELECT * FROM logs WHERE message LIKE '%' || :searchQuery || '%' OR eventType LIKE '%' || :searchQuery || '%' ORDER BY timestamp DESC")
    fun searchLogs(searchQuery: String): Flow<List<LogEntry>>

    @Query("DELETE FROM logs")
    suspend fun clearAllLogs()
    
    @Query("SELECT * FROM logs ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastLog(): LogEntry?
}
