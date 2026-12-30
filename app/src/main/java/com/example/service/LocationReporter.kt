package com.example.service

import com.example.data.local.ConfigPreferences
import com.example.data.model.LocationLogEntity
import com.example.data.remote.BotApiClient
import com.example.data.repository.LocationLogRepository
import com.example.domain.LocationPayloadData
import com.example.domain.MessageTemplateEngine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class ReportOutcome(
    val success: Boolean,
    val message: String,
)

class LocationReporter(
    private val configPreferences: ConfigPreferences,
    private val logRepository: LocationLogRepository,
    private val locationProvider: DeviceLocationProvider,
    private val botApiClient: BotApiClient,
) {
    private val sendMutex = Mutex()

    suspend fun sendOnce(modeLabel: String): ReportOutcome {
        if (!sendMutex.tryLock()) {
            return ReportOutcome(
                success = false,
                message = "Đang có tác vụ gửi khác chạy, vui lòng đợi...",
            )
        }

        try {
            TrackingStateManager.setSending(true)
            val now = System.currentTimeMillis()
            val config = configPreferences.getConfigOnce()

            if (!locationProvider.hasLocationPermission()) {
                val errMsg = "Chưa có quyền truy cập vị trí GPS"
                logRepository.insertLog(
                    LocationLogEntity(
                        timestampMillis = now,
                        mode = modeLabel,
                        success = false,
                        httpCode = null,
                        responseSummary = errMsg,
                        renderedMessage = "",
                    ),
                )
                TrackingStateManager.updateLastResult(
                    timestampMillis = now,
                    latitude = null,
                    longitude = null,
                    accuracyMeters = null,
                    address = null,
                    success = false,
                    statusText = errMsg,
                )
                return ReportOutcome(false, errMsg)
            }

            val captured = locationProvider.fetchBestLocation(config.highAccuracy)
            val battery = locationProvider.readBatteryPercent()

            if (captured == null) {
                val errMsg = "Không lấy được tọa độ GPS hiện tại. Hãy bật định vị thiết bị."
                logRepository.insertLog(
                    LocationLogEntity(
                        timestampMillis = now,
                        batteryPercent = battery,
                        mode = modeLabel,
                        success = false,
                        httpCode = null,
                        responseSummary = errMsg,
                        renderedMessage = "",
                    ),
                )
                TrackingStateManager.updateLastResult(
                    timestampMillis = now,
                    latitude = null,
                    longitude = null,
                    accuracyMeters = null,
                    address = null,
                    success = false,
                    statusText = errMsg,
                )
                return ReportOutcome(false, errMsg)
            }

            val nextCountToday = logRepository.getTodaySuccessCountOnce() + 1
            val payloadData = LocationPayloadData(
                timestampMillis = now,
                latitude = captured.latitude,
                longitude = captured.longitude,
                accuracyMeters = captured.accuracyMeters,
                address = captured.address,
                batteryPercent = battery,
                countToday = nextCountToday,
                mode = modeLabel,
                staffName = config.staffName,
            )

            val renderedText = MessageTemplateEngine.render(config.messageTemplate, payloadData)
            val result = botApiClient.sendMessage(
                apiUrl = config.apiUrl,
                chatId = config.chatId,
                text = renderedText,
            )

            logRepository.insertLog(
                LocationLogEntity(
                    timestampMillis = now,
                    latitude = captured.latitude,
                    longitude = captured.longitude,
                    accuracyMeters = captured.accuracyMeters,
                    address = captured.address,
                    batteryPercent = battery,
                    mode = modeLabel,
                    success = result.success,
                    httpCode = result.httpCode,
                    responseSummary = result.summary,
                    renderedMessage = renderedText,
                ),
            )

            TrackingStateManager.updateLastResult(
                timestampMillis = now,
                latitude = captured.latitude,
                longitude = captured.longitude,
                accuracyMeters = captured.accuracyMeters,
                address = captured.address,
                success = result.success,
                statusText = result.summary,
            )

            return ReportOutcome(result.success, result.summary)
        } finally {
            TrackingStateManager.setSending(false)
            sendMutex.unlock()
        }
    }
}
