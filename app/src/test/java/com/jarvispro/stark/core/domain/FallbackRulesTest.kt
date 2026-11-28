package com.jarvispro.stark.core.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FallbackRulesTest {

    @Test
    fun transientFailuresMayUseBackup() {
        assertTrue(AiFailure.RateLimited.isRecoverable())
        assertTrue(AiFailure.Timeout.isRecoverable())
        assertTrue(AiFailure.NetworkUnavailable.isRecoverable())
        assertTrue(AiFailure.ServerError(503).isRecoverable())
    }

    @Test
    fun keyAndRequestErrorsNeverUseBackup() {
        assertFalse(AiFailure.InvalidApiKey.isRecoverable())
        assertFalse(AiFailure.NoApiKey.isRecoverable())
        assertFalse(AiFailure.NoModelId.isRecoverable())
        assertFalse(AiFailure.NoBaseUrl.isRecoverable())
        assertFalse(AiFailure.InvalidBaseUrl.isRecoverable())
        assertFalse(AiFailure.RequestRejected(400).isRecoverable())
        assertFalse(AiFailure.BadResponse.isRecoverable())
        assertFalse(AiFailure.NoUsableModel.isRecoverable())
    }

    @Test
    fun exceptionMessagesAreUserSafe() {
        val message = AiException(AiFailure.InvalidApiKey).toAiMessage()
        assertFalse(message.contains("gsk_"))
        assertTrue(message.isNotBlank())
    }
}
