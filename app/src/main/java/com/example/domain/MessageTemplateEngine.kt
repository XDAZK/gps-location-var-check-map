package com.example.domain

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TemplateVariable(
    val token: String,
    val label: String,
    val sample: String,
)

data class TemplatePreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val content: String,
)

data class LocationPayloadData(
    val timestampMillis: Long = System.currentTimeMillis(),
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float? = null,
    val address: String? = null,
    val batteryPercent: Int? = null,
    val countToday: Int = 1,
    val mode: String = "Tự động (Mỗi 10 phút)",
    val staffName: String = "doanpx1@hdbank.com.vn",
)

object MessageTemplateEngine {
    const val DEFAULT_STAFF = "doanpx1@hdbank.com.vn"

    val DEFAULT_TEMPLATE = """
📍 [LOCATION] BÁO CÁO VỊ TRÍ ĐỊNH KỲ
━━━━━━━━━━━━━━━━━━━━━
👤 Nhân viên: {staff}
⏰ Thời gian: {time} - {date}
🧭 Tọa độ: {lat}, {lng}
🎯 Sai số GPS: ±{accuracy}m
📌 Địa chỉ: {address}
🗺 Bản đồ: {maps_url}
🔋 Pin thiết bị: {battery}%
📊 Số lần gửi hôm nay: {count}
⚙️ Chế độ: {mode}
━━━━━━━━━━━━━━━━━━━━━
✅ Hệ thống đã ghi nhận vị trí thành công!
    """.trimIndent()

    val PRESETS: List<TemplatePreset> = listOf(
        TemplatePreset(
            id = "standard",
            title = "Chi tiết chuẩn",
            subtitle = "Gồm địa chỉ, bản đồ, pin và số lượt",
            content = DEFAULT_TEMPLATE,
        ),
        TemplatePreset(
            id = "compact",
            title = "Ngắn gọn",
            subtitle = "Tối giản tọa độ và link Google Maps",
            content = """
📍 Check-in vị trí ({time} - {date})
👤 {staff}
🧭 {lat}, {lng} (±{accuracy}m)
🗺 {maps_url}
🔋 Pin: {battery}% | Lượt #{count}
            """.trimIndent(),
        ),
        TemplatePreset(
            id = "mytask",
            title = "Phong cách MyTask",
            subtitle = "Định dạng khung báo cáo như mẫu cũ",
            content = """
🔔 [MYTASK] CẬP NHẬT VỊ TRÍ NHÂN VIÊN
━━━━━━━━━━━━━━━━━━━━━
👤 Nhân viên: {staff}
⏰ Thời gian: {time} - {date}
📋 Mã báo cáo: [{datetime}] - Check-in định kỳ
📍 Tọa độ GPS: {lat}, {lng} (±{accuracy}m)
📌 Khu vực: {address}
🗺 Xem vị trí: {maps_url}
📊 Tổng lượt báo hôm nay: {count} lần
🔋 Pin hiện tại: {battery}%
🎯 Chế độ: {mode}
━━━━━━━━━━━━━━━━━━━━━
🎉 Hệ thống đã cập nhật tọa độ thành công!
            """.trimIndent(),
        ),
    )

    val VARIABLES: List<TemplateVariable> = listOf(
        TemplateVariable("{staff}", "Nhân viên", DEFAULT_STAFF),
        TemplateVariable("{time}", "Giờ", "08:30:15"),
        TemplateVariable("{date}", "Ngày", "29/12/2026"),
        TemplateVariable("{datetime}", "Ngày giờ", "2026-12-29 08:30:15"),
        TemplateVariable("{lat}", "Vĩ độ", "10.776889"),
        TemplateVariable("{lng}", "Kinh độ", "106.700806"),
        TemplateVariable("{accuracy}", "Sai số (m)", "12"),
        TemplateVariable("{address}", "Địa chỉ", "Phường Bến Nghé, Quận 1, TP.HCM"),
        TemplateVariable("{maps_url}", "Link Maps", "https://maps.google.com/?q=10.776889,106.700806"),
        TemplateVariable("{battery}", "Pin (%)", "86"),
        TemplateVariable("{count}", "Lượt hôm nay", "3"),
        TemplateVariable("{mode}", "Chế độ", "Tự động (Mỗi 10 phút)"),
    )

    fun buildMapsUrl(lat: Double, lng: Double): String {
        val latStr = formatCoord(lat)
        val lngStr = formatCoord(lng)
        return "https://maps.google.com/?q=$latStr,$lngStr"
    }

    fun formatCoord(value: Double): String = String.format(Locale.US, "%.6f", value)

    fun render(template: String, data: LocationPayloadData): String {
        val dateObj = Date(data.timestampMillis)
        val timeStr = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(dateObj)
        val dateStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(dateObj)
        val dateTimeStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(dateObj)
        val latStr = formatCoord(data.latitude)
        val lngStr = formatCoord(data.longitude)
        val accuracyStr = data.accuracyMeters?.let { String.format(Locale.US, "%.0f", it) } ?: "N/A"
        val addressStr = data.address?.takeIf { it.isNotBlank() } ?: "Không xác định được tên đường"
        val batteryStr = data.batteryPercent?.toString() ?: "--"
        val mapsUrl = buildMapsUrl(data.latitude, data.longitude)
        val staffStr = data.staffName.ifBlank { DEFAULT_STAFF }

        return template
            .replace("{staff}", staffStr)
            .replace("{time}", timeStr)
            .replace("{date}", dateStr)
            .replace("{datetime}", dateTimeStr)
            .replace("{lat}", latStr)
            .replace("{lng}", lngStr)
            .replace("{accuracy}", accuracyStr)
            .replace("{address}", addressStr)
            .replace("{maps_url}", mapsUrl)
            .replace("{battery}", batteryStr)
            .replace("{count}", data.countToday.toString())
            .replace("{mode}", data.mode)
    }
}
