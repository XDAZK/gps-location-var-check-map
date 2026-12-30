package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.ConfigPreferences
import com.example.data.remote.BotApiClient
import com.example.data.repository.LocationLogRepository
import com.example.service.DeviceLocationProvider
import com.example.service.LocationReporter

class AppContainer(application: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(application) }
    val configPreferences: ConfigPreferences by lazy { ConfigPreferences(application) }
    val logRepository: LocationLogRepository by lazy { LocationLogRepository(database.locationLogDao()) }
    val botApiClient: BotApiClient by lazy { BotApiClient() }
    val locationProvider: DeviceLocationProvider by lazy { DeviceLocationProvider(application) }
    val locationReporter: LocationReporter by lazy {
        LocationReporter(
            configPreferences = configPreferences,
            logRepository = logRepository,
            locationProvider = locationProvider,
            botApiClient = botApiClient,
        )
    }
}

class LocPingApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
