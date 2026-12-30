package com.example.data.repository

import com.example.data.local.LocationLogDao
import com.example.data.model.LocationLogEntity
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class LocationLogRepository(private val dao: LocationLogDao) {
    val allLogs: Flow<List<LocationLogEntity>> = dao.getAllLogs()
    val recentLogs: Flow<List<LocationLogEntity>> = dao.getRecentLogs(5)
    val failedCount: Flow<Int> = dao.observeFailedCount()

    fun observeTodaySuccessCount(): Flow<Int> = dao.observeTodaySuccessCount(startOfTodayMillis())

    suspend fun getTodaySuccessCountOnce(): Int = dao.getTodaySuccessCountOnce(startOfTodayMillis())

    suspend fun insertLog(log: LocationLogEntity): Long = dao.insertLog(log)

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun deleteAll() = dao.deleteAll()

    companion object {
        fun startOfTodayMillis(): Long {
            return Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
    }
}
