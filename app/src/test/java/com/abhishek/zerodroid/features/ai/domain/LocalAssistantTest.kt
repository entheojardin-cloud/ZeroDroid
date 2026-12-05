package com.abhishek.zerodroid.features.ai.domain

import org.junit.Assert.*
import org.junit.Test

class LocalAssistantTest {
    @Test fun endpointIsFixedToLoopback() {
        assertEquals("http://127.0.0.1:8080/v1/chat/completions", LocalAssistant.endpoint(8080).toString())
        assertTrue(runCatching { LocalAssistant.endpoint(80) }.isFailure)
    }

    @Test fun requestHasNoTools() {
        val request = LocalAssistant.request("local-model", LocalAssistant.Task.EXPLAIN, "Completed trials: 2")
        assertFalse(request.has("tools"))
        assertFalse(request.getBoolean("stream"))
        assertEquals(2, request.getJSONArray("messages").length())
    }

    @Test fun responseIsTextOnly() {
        assertEquals("Review results.", LocalAssistant.parseResponse("""{"choices":[{"message":{"content":"Review results."}}]}"""))
        assertTrue(runCatching {
            LocalAssistant.parseResponse("""{"choices":[{"message":{"content":"x","tool_calls":[{}]}}]}""")
        }.isFailure)
    }
}
