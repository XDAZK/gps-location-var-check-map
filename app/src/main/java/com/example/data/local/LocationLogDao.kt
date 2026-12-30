package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.LocationLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LocationLogDao {
    @Query("SELECT * FROM location_logs ORDER BY timestampMillis DESC")
    fun getAllLogs(): Flow<List<LocationLogEntity>>

    @Query("SELECT * FROM location_logs ORDER BY timestampMillis DESC LIMIT :limit")
    fun getRecentLogs(limit: Int): Flow<List<LocationLogEntity>>

    @Query("SELECT COUNT(*) FROM location_logs WHERE success = 1 AND timestampMillis >= :startOfDayMillis")
    fun observeTodaySuccessCount(startOfDayMillis: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM location_logs WHERE success = 1 AND timestampMillis >= :startOfDayMillis")
    suspend fun getTodaySuccessCountOnce(startOfDayMillis: Long): Int

    @Query("SELECT COUNT(*) FROM location_logs WHERE success = 0")
    fun observeFailedCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: LocationLogEntity): Long

    @Query("DELETE FROM location_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM location_logs")
    suspend fun deleteAll()
}
