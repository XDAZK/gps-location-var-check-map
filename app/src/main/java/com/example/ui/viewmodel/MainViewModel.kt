package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.model.LocationLogEntity
import com.example.data.model.TrackingConfig
import com.example.domain.MessageTemplateEngine
import com.example.service.TrackingRuntimeState
import com.example.service.TrackingStateManager
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
    val config: TrackingConfig = TrackingConfig(
        apiUrl = "",
        chatId = "",
        staffName = MessageTemplateEngine.DEFAULT_STAFF,
        intervalMinutes = 10,
        highAccuracy = true,
        messageTemplate = MessageTemplateEngine.DEFAULT_TEMPLATE,
    ),
    val runtime: TrackingRuntimeState = TrackingRuntimeState(),
    val logs: List<LocationLogEntity> = emptyList(),
    val todaySuccessCount: Int = 0,
    val totalFailedCount: Int = 0,
    val isConfigLoaded: Boolean = false,
)

class MainViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val uiState: StateFlow<MainUiState> = combine(
        container.configPreferences.configFlow,
        TrackingStateManager.state,
        container.logRepository.allLogs,
        container.logRepository.observeTodaySuccessCount(),
        container.logRepository.failedCount,
    ) { config, runtime, logs, todaySuccess, failed ->
        MainUiState(
            config = config,
            runtime = runtime,
            logs = logs,
            todaySuccessCount = todaySuccess,
            totalFailedCount = failed,
            isConfigLoaded = true,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(),
    )

    fun sendNow() {
        viewModelScope.launch {
            val outcome = container.locationReporter.sendOnce("Thủ công (Trong ứng dụng)")
            _events.emit(outcome.message)
        }
    }

    fun saveTemplate(template: String) {
        viewModelScope.launch {
            container.configPreferences.saveTemplate(template)
            _events.emit("Đã lưu mẫu tin nhắn")
        }
    }

    fun saveSettings(
        apiUrl: String,
        chatId: String,
        staffName: String,
        intervalMinutes: Int,
        highAccuracy: Boolean,
    ) {
        viewModelScope.launch {
            val cleanUrl = apiUrl.trim()
            if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
                _events.emit("URL API phải bắt đầu bằng http:// hoặc https://")
                return@launch
            }
            if (chatId.trim().isEmpty()) {
                _events.emit("Chat ID không được để trống")
                return@launch
            }
            container.configPreferences.saveSettings(
                apiUrl = cleanUrl,
                chatId = chatId.trim(),
                staffName = staffName.trim(),
                intervalMinutes = intervalMinutes.coerceIn(1, 180),
                highAccuracy = highAccuracy,
            )
            _events.emit("Đã lưu cấu hình API & lịch gửi")
        }
    }

    fun clearAllLogs() {
        viewModelScope.launch {
            container.logRepository.deleteAll()
            _events.emit("Đã xóa toàn bộ lịch sử gửi")
        }
    }

    fun deleteLog(id: Long) {
        viewModelScope.launch {
            container.logRepository.deleteById(id)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
