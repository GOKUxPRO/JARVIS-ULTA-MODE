package com.jarvispro.stark.core.data

import java.util.Locale

private const val PLACEHOLDER = "--"

fun formatBatteryPercent(percent: Int?): String =
    percent?.let { "$it%" } ?: PLACEHOLDER

fun formatBatteryTemperature(celsius: Float?): String =
    celsius?.let { "%.1f°C".format(Locale.US, it) } ?: PLACEHOLDER

fun formatBatteryVoltage(millivolts: Int?): String =
    millivolts?.let { "%.2f V".format(Locale.US, it / 1000f) } ?: PLACEHOLDER

fun formatChargingState(isCharging: Boolean?): String = when (isCharging) {
    true -> "Charging"
    false -> "On battery"
    null -> PLACEHOLDER
}

fun formatConnection(type: ConnectionType): String = when (type) {
    ConnectionType.NONE -> "No link"
    ConnectionType.WIFI -> "Wi-Fi"
    ConnectionType.CELLULAR -> "Cellular"
    ConnectionType.ETHERNET -> "Ethernet"
    ConnectionType.OTHER -> "Other"
}
