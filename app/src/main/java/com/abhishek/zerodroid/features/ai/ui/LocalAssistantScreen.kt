package com.abhishek.zerodroid.features.ai.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.core.ui.zd.ZdStat
import com.abhishek.zerodroid.features.ai.domain.LocalAssistant
import com.abhishek.zerodroid.features.ai.domain.LocalAssistantClient
import com.abhishek.zerodroid.features.nfc.data.NfcLocalRecordStore
import com.abhishek.zerodroid.features.nfc.domain.NfcLabRecords
import com.abhishek.zerodroid.features.nfc.domain.NfcLabRun
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun LocalAssistantScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val client = remember { LocalAssistantClient() }
    var port by remember { mutableStateOf("8080") }
    var model by remember { mutableStateOf("") }
    var task by remember { mutableStateOf(LocalAssistant.Task.EXPLAIN) }
    var aggregate by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("Not connected") }
    var job by remember { mutableStateOf<Job?>(null) }
    val busy = job != null
    DisposableEffect(client) { onDispose { job?.cancel(); client.cancel() } }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ZdCard {
            Text("LOCAL AI ASSISTANT", style = ZdType.Heading, color = ZdColors.Accent)
            Text("Connect to an OpenAI-compatible model server already running on this phone. A model runtime and model weights are not bundled.", style = ZdType.BodySmall)
            ZdStat("Connection", "127.0.0.1 only")
            ZdStat("Status", status)
            OutlinedTextField(port, { port = it.take(5) }, label = { Text("Local server port") },
                singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(model, { model = it.take(128) }, label = { Text("Model name (server model ID)") },
                singleLine = true, enabled = !busy, modifier = Modifier.fillMaxWidth())
            Text("No cloud endpoint, API key, shell, card writes, radio commands or autonomous tool execution. The other local server must be trusted; it could have its own network access.", style = ZdType.Caption, color = ZdColors.Text2)
        }
        ZdCard {
            Text("01 · CHOOSE A DIAGNOSTIC TASK", style = ZdType.Label, color = ZdColors.Accent)
            LocalAssistant.Task.entries.forEach { item ->
                OutlinedButton(onClick = { task = item }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text((if (task == item) "Selected: " else "") + item.label)
                }
            }
            Text("02 · REVIEW THE DATA", style = ZdType.Label, color = ZdColors.Accent)
            OutlinedButton(onClick = {
                val loaded = runCatching {
                    NfcLocalRecordStore(context, "nfc-physical-lab-v1.txt").read()?.let(NfcLabRecords::decode) ?: NfcLabRun()
                }
                aggregate = loaded.getOrNull()?.let { run ->
                    val metrics = NfcLabRecords.reliability(run)
                    "Completed trials: ${metrics.trials}\nDiscovery: ${metrics.discoveryRate}\nNFC-V metadata: ${metrics.metadataRate}"
                }
                status = if (loaded.isSuccess) "Aggregate ready for review" else "Could not read lab records"
            }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Load saved NFC lab summary") }
            aggregate?.let { Text(it, style = ZdType.BodySmall) }
            Text("Only these aggregate counts and the selected question are sent. No UID, location, card content or protected data.", style = ZdType.Caption, color = ZdColors.Text2)
            val validPort = port.toIntOrNull()?.takeIf { it in 1024..65535 }
            OutlinedButton(onClick = {
                val selectedPort = validPort ?: return@OutlinedButton
                val data = aggregate ?: return@OutlinedButton
                result = ""
                status = "Requesting local model…"
                job = scope.launch {
                    try {
                        result = withContext(Dispatchers.IO) { client.complete(selectedPort, model, task, data) }
                        status = "Response received"
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { status = "Local request failed. Check server, port and model ID." }
                    finally { job = null }
                }
            }, enabled = !busy && validPort != null && model.isNotBlank() && aggregate != null,
                modifier = Modifier.fillMaxWidth()) { Text("Ask local AI") }
            if (busy) OutlinedButton(onClick = {
                job?.cancel()
                client.cancel()
                status = "Cancelled"
            }, modifier = Modifier.fillMaxWidth()) { Text("Stop request") }
        }
        ZdCard {
            Text("03 · MODEL RESPONSE", style = ZdType.Label, color = ZdColors.Accent)
            Text(result.ifBlank { "No model response yet." }, style = ZdType.BodySmall)
            Text("AI can be wrong. Responses are plain text, never executed, and are not saved by this screen.", style = ZdType.Caption, color = ZdColors.Text2)
            OutlinedButton(onClick = { result = ""; aggregate = null; status = "Not connected" },
                enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Clear session") }
        }
    }
}
