
package com.jarvispro.stark

import android.content.Context
import com.jarvispro.stark.core.data.AiSettingsRepository
import com.jarvispro.stark.core.data.BatteryRepository
import com.jarvispro.stark.core.data.ConnectivityRepository
import com.jarvispro.stark.core.data.SettingsRepository
import com.jarvispro.stark.core.domain.AiProvider
import com.jarvispro.stark.core.network.GroqProvider
import com.jarvispro.stark.core.security.SecureKeyStore

/**
 * Manual dependency container. Koin is deferred until the dependency graph needs it.
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val batteryRepository = BatteryRepository(appContext)
    val connectivityRepository = ConnectivityRepository(appContext)
    val settingsRepository = SettingsRepository()

    val secureKeyStore = SecureKeyStore(appContext)
    val aiSettingsRepository = AiSettingsRepository(appContext, secureKeyStore)
    val groqProvider: AiProvider = GroqProvider()
}