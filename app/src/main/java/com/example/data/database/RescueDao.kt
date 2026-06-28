package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RescueDao {
    @Query("SELECT * FROM rescue_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<RescueLog>>

    @Query("SELECT * FROM rescue_logs WHERE isFavorite = 1 ORDER BY timestamp DESC")
    fun getFavoriteLogs(): Flow<List<RescueLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: RescueLog): Long

    @Update
    suspend fun updateLog(log: RescueLog)

    @Query("DELETE FROM rescue_logs WHERE id = :id")
    suspend fun deleteLogById(id: Int)

    @Query("DELETE FROM rescue_logs")
    suspend fun deleteAllLogs()
}
