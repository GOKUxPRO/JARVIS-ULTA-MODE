package com.jarvispro.stark.core.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TelemetryFormatterTest {

    @Test
    fun batteryPercentIsFormatted() {
        assertEquals("72%", formatBatteryPercent(72))
    }

    @Test
    fun missingBatteryPercentShowsPlaceholder() {
        assertEquals("--", formatBatteryPercent(null))
    }

    @Test
    fun temperatureUsesOneDecimalPlace() {
        assertEquals("36.5°C", formatBatteryTemperature(36.5f))
    }

    @Test
    fun missingTemperatureShowsPlaceholder() {
        assertEquals("--", formatBatteryTemperature(null))
    }

    @Test
    fun voltageIsShownInVolts() {
        assertEquals("4.12 V", formatBatteryVoltage(4120))
    }

    @Test
    fun missingVoltageShowsPlaceholder() {
        assertEquals("--", formatBatteryVoltage(null))
    }

    @Test
    fun chargingStatesAreDescribedHonestly() {
        assertEquals("Charging", formatChargingState(true))
        assertEquals("On battery", formatChargingState(false))
        assertEquals("--", formatChargingState(null))
    }

    @Test
    fun connectionTypesHaveLabels() {
        assertEquals("No link", formatConnection(ConnectionType.NONE))
        assertEquals("Wi-Fi", formatConnection(ConnectionType.WIFI))
        assertEquals("Cellular", formatConnection(ConnectionType.CELLULAR))
        assertEquals("Ethernet", formatConnection(ConnectionType.ETHERNET))
        assertEquals("Other", formatConnection(ConnectionType.OTHER))
    }
}
