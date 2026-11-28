package com.jarvispro.stark

import android.content.Context
import com.jarvispro.stark.core.data.BatteryRepository
import com.jarvispro.stark.core.data.ConnectivityRepository
import com.jarvispro.stark.core.data.SettingsRepository

/**
 * Manual dependency container. Milestone 1 has few dependencies, so Koin is deferred.
 * Decision recorded in PROJECT_STATUS.md.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val batteryRepository = BatteryRepository(appContext)
    val connectivityRepository = ConnectivityRepository(appContext)
    val settingsRepository = SettingsRepository()
}
