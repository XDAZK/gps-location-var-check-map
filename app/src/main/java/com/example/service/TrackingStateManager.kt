package com.example.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class TrackingRuntimeState(
    val isRunning: Boolean = false,
    val isSending: Boolean = false,
    val nextTriggerElapsedRealtime: Long = 0L,
    val nextTriggerWallMillis: Long = 0L,
    val intervalMinutes: Int = 10,
    val lastLatitude: Double? = null,
    val lastLongitude: Double? = null,
    val lastAccuracyMeters: Float? = null,
    val lastAddress: String? = null,
    val lastSentAtMillis: Long? = null,
    val lastSuccess: Boolean? = null,
    val lastStatusText: String? = null,
)

object TrackingStateManager {
    private val _state = MutableStateFlow(TrackingRuntimeState())
    val state: StateFlow<TrackingRuntimeState> = _state.asStateFlow()

    fun setRunning(running: Boolean, intervalMinutes: Int = _state.value.intervalMinutes) {
        _state.update {
            it.copy(
                isRunning = running,
                intervalMinutes = intervalMinutes,
                nextTriggerElapsedRealtime = if (running) it.nextTriggerElapsedRealtime else 0L,
                nextTriggerWallMillis = if (running) it.nextTriggerWallMillis else 0L,
            )
        }
    }

    fun setNextTrigger(elapsedRealtime: Long, wallMillis: Long, intervalMinutes: Int) {
        _state.update {
            it.copy(
                nextTriggerElapsedRealtime = elapsedRealtime,
                nextTriggerWallMillis = wallMillis,
                intervalMinutes = intervalMinutes,
            )
        }
    }

    fun setSending(sending: Boolean) {
        _state.update { it.copy(isSending = sending) }
    }

    fun updateLastResult(
        timestampMillis: Long,
        latitude: Double?,
        longitude: Double?,
        accuracyMeters: Float?,
        address: String?,
        success: Boolean,
        statusText: String,
    ) {
        _state.update {
            it.copy(
                lastSentAtMillis = timestampMillis,
                lastLatitude = latitude ?: it.lastLatitude,
                lastLongitude = longitude ?: it.lastLongitude,
                lastAccuracyMeters = accuracyMeters ?: it.lastAccuracyMeters,
                lastAddress = address ?: it.lastAddress,
                lastSuccess = success,
                lastStatusText = statusText,
            )
        }
    }
}
