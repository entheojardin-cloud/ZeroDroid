package com.abhishek.zerodroid.features.coding

internal data class CodingTurn(val request: String, val response: String)
internal data class CodingMessage(val role: String, val content: String)
internal data class CodingBlock(val language: String?, val text: String, val isCode: Boolean)

internal object CodingConversation {
    const val MAX_TURNS = 8
    private const val CONTEXT_BYTES = 3000

    fun append(turns: List<CodingTurn>, turn: CodingTurn): List<CodingTurn> =
        (turns + turn).takeLast(MAX_TURNS)

    /** Preserve the complete current request. Add complete recent pairs only when they fit. */
    fun messages(turns: List<CodingTurn>, request: String, includeHistory: Boolean): List<CodingMessage> {
        val result = mutableListOf(CodingMessage("user", request))
        if (!includeHistory) return result
        var remaining = CONTEXT_BYTES - request.toByteArray(Charsets.UTF_8).size
        for (turn in turns.asReversed()) {
            val cost = turn.request.toByteArray(Charsets.UTF_8).size +
                turn.response.toByteArray(Charsets.UTF_8).size + 48
            if (cost > remaining) break
            result.add(0, CodingMessage("assistant", turn.response))
            result.add(0, CodingMessage("user", turn.request))
            remaining -= cost
        }
        return result
    }

    /** Render fenced code separately without evaluating markup or executing anything. */
    fun blocks(text: String): List<CodingBlock> {
        val result = mutableListOf<CodingBlock>()
        val pending = mutableListOf<String>()
        var inCode = false
        var language: String? = null
        fun flush() {
            if (pending.isNotEmpty()) {
                result.add(CodingBlock(language, pending.joinToString("\n"), inCode))
                pending.clear()
            }
        }
        for (line in text.split('\n')) {
            val trimmed = line.trim()
            if (!inCode && trimmed.startsWith("```") && !trimmed.drop(3).contains('`')) {
                flush()
                inCode = true
                language = trimmed.drop(3).trim().take(30).ifBlank { null }
            } else if (inCode && trimmed == "```") {
                flush()
                inCode = false
                language = null
            } else {
                pending.add(line)
            }
        }
        flush()
        return result
    }

    fun transcript(turns: List<CodingTurn>): String =
        turns.joinToString("\n\n") { "## Request\n" + it.request + "\n\n## Response\n" + it.response }
}
