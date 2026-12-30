package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "location_logs")
data class LocationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMillis: Long = System.currentTimeMillis(),
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyMeters: Float? = null,
    val address: String? = null,
    val batteryPercent: Int? = null,
    val mode: String,
    val success: Boolean,
    val httpCode: Int? = null,
    val responseSummary: String,
    val renderedMessage: String,
)
