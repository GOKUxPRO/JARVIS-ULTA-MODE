package com.jarvispro.stark.core.network

import com.jarvispro.stark.core.domain.AiException
import com.jarvispro.stark.core.domain.AiFailure
import com.jarvispro.stark.core.domain.ChatMessage
import com.jarvispro.stark.core.domain.ChatRequest
import com.jarvispro.stark.core.domain.ChatRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class GroqJsonTest {

    @Test
    fun contentDeltaIsExtractedFromStreamLine() {
        val line = """data: {"choices":[{"index":0,"delta":{"content":"Hel"}}]}"""
        assertEquals(StreamEvent.Text("Hel"), parseStreamLine(line))
    }

    @Test
    fun doneMarkerEndsStream() {
        assertEquals(StreamEvent.Done, parseStreamLine("data: [DONE]"))
    }

    @Test
    fun nonDataLinesAreSkipped() {
        assertEquals(StreamEvent.Skip, parseStreamLine(""))
        assertEquals(StreamEvent.Skip, parseStreamLine(": keep-alive"))
        assertEquals(StreamEvent.Skip, parseStreamLine("event: message"))
    }

    @Test
    fun deltaWithoutContentIsSkipped() {
        val line = """data: {"choices":[{"delta":{"role":"assistant"}}]}"""
        assertEquals(StreamEvent.Skip, parseStreamLine(line))
    }

    @Test
    fun nullContentIsSkipped() {
        val line = """data: {"choices":[{"delta":{"content":null}}]}"""
        assertEquals(StreamEvent.Skip, parseStreamLine(line))
    }

    @Test
    fun emptyContentIsSkipped() {
        val line = """data: {"choices":[{"delta":{"content":""}}]}"""
        assertEquals(StreamEvent.Skip, parseStreamLine(line))
    }

    @Test
    fun errorPayloadInStreamFails() {
        assertThrows(AiException::class.java) {
            parseStreamLine("""data: {"error":{"message":"boom"}}""")
        }
    }

    @Test
    fun completionContentIsExtracted() {
        val body = """{"choices":[{"message":{"role":"assistant","content":"Hello sir."}}]}"""
        assertEquals("Hello sir.", parseCompletion(body))
    }

    @Test
    fun completionWithoutChoicesIsBadResponse() {
        val error = assertThrows(AiException::class.java) {
            parseCompletion("""{"choices":[]}""")
        }
        assertEquals(AiFailure.BadResponse, error.failure)
    }

    @Test
    fun modelIdsAreParsedAndSorted() {
        val body = """{"data":[{"id":"zeta-model"},{"id":"alpha-model"}]}"""
        assertEquals(listOf("alpha-model", "zeta-model"), parseModelIds(body))
    }

    @Test
    fun modelListWithoutDataIsBadResponse() {
        val error = assertThrows(AiException::class.java) {
            parseModelIds("""{"object":"list"}""")
        }
        assertEquals(AiFailure.BadResponse, error.failure)
    }

    @Test
    fun successStatusHasNoFailure() {
        assertNull(failureForStatus(200))
    }

    @Test
    fun authStatusesMapToInvalidKey() {
        assertEquals(AiFailure.InvalidApiKey, failureForStatus(401))
        assertEquals(AiFailure.InvalidApiKey, failureForStatus(403))
    }

    @Test
    fun rateLimitMapsToRateLimited() {
        assertEquals(AiFailure.RateLimited, failureForStatus(429))
    }

    @Test
    fun clientErrorMapsToRequestRejected() {
        assertEquals(AiFailure.RequestRejected(404), failureForStatus(404))
    }

    @Test
    fun serverErrorMapsToServerError() {
        assertEquals(AiFailure.ServerError(503), failureForStatus(503))
    }

    @Test
    fun requestBodyContainsModelAndStreamFlag() {
        val request = ChatRequest(
            model = "example-model-id",
            messages = listOf(ChatMessage(ChatRole.USER, "Hi")),
        )
        val body = org.json.JSONObject(buildChatBody(request, stream = true))
        assertEquals("example-model-id", body.getString("model"))
        assertEquals(true, body.getBoolean("stream"))
        assertEquals("user", body.getJSONArray("messages").getJSONObject(0).getString("role"))
    }

    @Test
    fun blankApiKeyIsRejectedBeforeNetwork() {
        val error = assertThrows(AiException::class.java) { requireApiKey("   ") }
        assertEquals(AiFailure.NoApiKey, error.failure)
    }
}