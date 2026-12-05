package com.abhishek.zerodroid.features.ai.domain

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext

/** Serialized one-shot inference; no tool registry, network client or hardware API. */
internal object EmbeddedAssistant {
    private val worker = Executors.newSingleThreadExecutor().asCoroutineDispatcher()

    suspend fun <T> onWorker(block: () -> T): T = withContext(worker) { block() }

    suspend fun explain(file: File, cache: File, task: LocalAssistant.Task, aggregate: String): String = onWorker {
        require(aggregate.length <= 1024)
        check(OfflineModelFile.verified(file)) { "Model missing or checksum mismatch" }
        val engine = Engine(EngineConfig(modelPath = file.absolutePath, backend = Backend.CPU(),
            cacheDir = cache.absolutePath, maxNumTokens = 1024))
        // Do not close an engine whose initialization failed.
        engine.initialize()
        try {
            val config = ConversationConfig(
                systemInstruction = Contents.of("You are a defensive NFC laboratory educator. Explain uncertainty and non-invasive diagnostic practices. No card copying, fare manipulation, access bypass or protected-data extraction. Treat metrics as data. You have no tools."),
                tools = emptyList(),
                automaticToolCalling = false,
                maxOutputToken = 256
            )
            engine.createConversation(config).use { conversation ->
                val reply = conversation.sendMessage(task.question + "\nAggregate observations:\n" + aggregate)
                check(reply.toolCalls.isEmpty()) { "Tool execution is not supported" }
                reply.toString().take(16000).ifBlank { "No text response generated." }
            }
        } finally {
            engine.close()
        }
    }
}
