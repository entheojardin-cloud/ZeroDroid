package com.abhishek.zerodroid.features.coding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CodingConversationTest {
    @Test fun contextPreservesRecentPairsAndCurrentRequest() {
        val turns = listOf(CodingTurn("x".repeat(3000), "old"), CodingTurn("previous", "answer"))
        val messages = CodingConversation.messages(turns, "follow up", true)
        assertEquals(listOf("user", "assistant", "user"), messages.map { it.role })
        assertEquals(listOf("previous", "answer", "follow up"), messages.map { it.content })
        assertEquals(listOf(CodingMessage("user", "follow up")), CodingConversation.messages(turns, "follow up", false))
    }

    @Test fun historyHasBoundedSize() {
        var turns = emptyList<CodingTurn>()
        repeat(12) { turns = CodingConversation.append(turns, CodingTurn("request $it", "answer")) }
        assertEquals(8, turns.size)
        assertEquals("request 4", turns.first().request)
    }

    @Test fun fencedCodeIsSeparatedFromProse() {
        val blocks = CodingConversation.blocks("Intro\n```python\nprint(1)\n```\nDone")
        assertEquals(3, blocks.size)
        assertEquals(CodingBlock("python", "print(1)", true), blocks[1])
        assertTrue(!blocks.first().isCode && !blocks.last().isCode)
    }

    @Test fun unfinishedCodeFenceStillDisplaysText() {
        assertEquals(listOf(CodingBlock("kotlin", "val x = 1", true)),
            CodingConversation.blocks("```kotlin\nval x = 1"))
    }
}
