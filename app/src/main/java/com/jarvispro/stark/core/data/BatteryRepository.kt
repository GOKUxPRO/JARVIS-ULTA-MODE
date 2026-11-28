package com.jarvispro.stark.core.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/** Values are null when the device does not report them. Never fabricate them. */
data class BatteryStatus(
    val percent: Int? = null,
    val isCharging: Boolean? = null,
    val temperatureCelsius: Float? = null,
    val voltageMillivolts: Int? = null,
)

/** Observes the system battery broadcast. Requires no permission. */
class BatteryRepository(context: Context) {

    private val appContext = context.applicationContext

    fun observe(): Flow<BatteryStatus> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                trySend(intent.toBatteryStatus())
            }
        }
        val sticky = ContextCompat.registerReceiver(
            appContext,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        sticky?.let { trySend(it.toBatteryStatus()) }
        awaitClose { appContext.unregisterReceiver(receiver) }
    }.distinctUntilChanged()
}

private fun Intent.toBatteryStatus(): BatteryStatus {
    val level = getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = getIntExtra(BatteryManager.EXTRA_SCALE, -1)
    val percent = if (level >= 0 && scale > 0) level * 100 / scale else null

    val charging = when (getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
        BatteryManager.BATTERY_STATUS_CHARGING,
        BatteryManager.BATTERY_STATUS_FULL -> true
        BatteryManager.BATTERY_STATUS_DISCHARGING,
        BatteryManager.BATTERY_STATUS_NOT_CHARGING -> false
        else -> null
    }

    val temperatureTenths = getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
    val temperature = if (temperatureTenths == Int.MIN_VALUE) null else temperatureTenths / 10f

    val voltage = getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1).takeIf { it > 0 }

    return BatteryStatus(
        percent = percent,
        isCharging = charging,
        temperatureCelsius = temperature,
        voltageMillivolts = voltage,
    )
}
