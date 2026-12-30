package com.example.data.model

data class TrackingConfig(
    val apiUrl: String,
    val chatId: String,
    val staffName: String,
    val intervalMinutes: Int,
    val highAccuracy: Boolean,
    val messageTemplate: String,
)
