package com.jarvispro.stark.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FallbackRulesTest {

    @Test
    fun transientFailuresAllowBackup() {
        assertTrue(AiFailure.RateLimited.isRecoverable())
        assertTrue(AiFailure.Timeout.isRecoverable())
        assertTrue(AiFailure.NetworkUnavailable.isRecoverable())
        assertTrue(AiFailure.ServerError(503).isRecoverable())
    }

    @Test
    fun keyAndRequestFailuresNeverSwitchProvider() {
        assertFalse(AiFailure.InvalidApiKey.isRecoverable())
        assertFalse(AiFailure.RequestRejected(400).isRecoverable())
        assertFalse(AiFailure.NoApiKey.isRecoverable())
        assertFalse(AiFailure.NoBaseUrl.isRecoverable())
    }
}