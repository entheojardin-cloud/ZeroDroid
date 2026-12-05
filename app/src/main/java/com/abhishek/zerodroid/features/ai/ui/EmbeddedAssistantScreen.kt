package com.abhishek.zerodroid.features.ai.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.abhishek.zerodroid.features.ai.domain.EmbeddedAssistant
import com.abhishek.zerodroid.features.ai.domain.LocalAssistant
import com.abhishek.zerodroid.features.ai.domain.OfflineModelFile
import com.abhishek.zerodroid.features.nfc.data.NfcLocalRecordStore
import com.abhishek.zerodroid.features.nfc.domain.NfcLabRecords
import com.abhishek.zerodroid.features.nfc.domain.NfcLabRun
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun AiWorkspaceScreen() {
    var serverMode by remember { mutableStateOf(false) }
    if (serverMode) Column(Modifier.fillMaxSize()) {
        OutlinedButton(onClick = { serverMode = false }) { Text("Back to embedded AI") }
        LocalAssistantScreen()
    } else EmbeddedAssistantScreen(onServer = { serverMode = true })
}

@Composable
private fun EmbeddedAssistantScreen(onServer: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val file = remember(context) { File(context.noBackupFilesDir, OfflineModelFile.NAME) }
    val supported = Build.SUPPORTED_ABIS.contains("arm64-v8a")
    var installed by remember(file) { mutableStateOf(file.isFile) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Model has not been loaded") }
    var aggregate by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf("") }
    var task by remember { mutableStateOf(LocalAssistant.Task.EXPLAIN) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !busy) {
            busy = true
            status = "Copying and verifying model…"
            scope.launch {
                try {
                    EmbeddedAssistant.onWorker {
                        val input = context.contentResolver.openInputStream(uri) ?: error("Cannot open file")
                        input.use { OfflineModelFile.importModel(it, file) }
                    }
                    installed = true
                    status = "Verified model imported"
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) { status = e.message?.take(160) ?: "Import failed" }
                finally { busy = false }
            }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ZdCard {
            Text("ZERODROID · EMBEDDED AI", style = ZdType.Heading, color = ZdColors.Accent)
            ZdStat("Runtime", "LiteRT-LM · CPU")
            ZdStat("Model", "Qwen3 0.6B · pinned model")
            ZdStat("Model file", if (installed) "Present; verified before use" else "Not imported")
            ZdStat("Status", status)
            Text("No separate server is required. Model weights must be imported once. This screen does not send prompts to a server.", style = ZdType.BodySmall)
            if (!supported) Text("This initial native backend requires arm64 Android.", color = ZdColors.Critical)
            OutlinedButton(onClick = {
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(OfflineModelFile.SOURCE))) }
            }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Open verified model source (614 MB)") }
            OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }, enabled = !busy && supported,
                modifier = Modifier.fillMaxWidth()) { Text("Import model file") }
            OutlinedButton(onClick = {
                busy = true
                scope.launch {
                    try {
                        val removed = EmbeddedAssistant.onWorker { !file.exists() || file.delete() }
                        installed = file.exists()
                        status = if (removed) "Model removed" else "Could not remove model"
                    } finally { busy = false }
                }
            }, enabled = installed && !busy, modifier = Modifier.fillMaxWidth()) { Text("Remove imported model") }
        }
        ZdCard {
            Text("01 · CHOOSE A TASK", style = ZdType.Label, color = ZdColors.Accent)
            LocalAssistant.Task.entries.forEach { item ->
                OutlinedButton(onClick = { task = item }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text((if (item == task) "Selected: " else "") + item.label)
                }
            }
            Text("02 · REVIEW THE INPUT", style = ZdType.Label, color = ZdColors.Accent)
            OutlinedButton(onClick = {
                busy = true
                scope.launch {
                    try {
                        aggregate = EmbeddedAssistant.onWorker {
                            val run = NfcLocalRecordStore(context, "nfc-physical-lab-v1.txt").read()?.let(NfcLabRecords::decode) ?: NfcLabRun()
                            val metrics = NfcLabRecords.reliability(run)
                            "Completed trials: ${metrics.trials}\nDiscovery: ${metrics.discoveryRate}\nNFC-V metadata: ${metrics.metadataRate}"
                        }
                        status = "Summary ready"
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { aggregate = null; status = "Could not read lab records" }
                    finally { busy = false }
                }
            }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Load saved lab summary") }
            aggregate?.let { Text(it, style = ZdType.BodySmall) }
            OutlinedButton(onClick = {
                val data = aggregate ?: return@OutlinedButton
                busy = true
                result = ""
                status = "Checking model and generating on CPU…"
                scope.launch {
                    try {
                        result = EmbeddedAssistant.explain(file, context.cacheDir, task, data)
                        status = "Local inference complete"
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { status = "Inference failed. Check model and available memory." }
                    catch (_: LinkageError) { status = "Native runtime unavailable on this device." }
                    finally { busy = false }
                }
            }, enabled = supported && installed && aggregate != null && !busy, modifier = Modifier.fillMaxWidth()) { Text("Run offline AI") }
            Text("Generation is bounded and the engine is closed afterward. This first build has no immediate native stop control; wait for the current request to finish.", style = ZdType.Caption, color = ZdColors.Text2)
        }
        ZdCard {
            Text("03 · RESPONSE", style = ZdType.Label, color = ZdColors.Accent)
            Text(result.ifBlank { "No response yet." }, style = ZdType.BodySmall)
            Text("Plain text only. No tools, commands or hardware operations are executed.", style = ZdType.Caption)
            OutlinedButton(onClick = { result = ""; aggregate = null }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Clear") }
        }
        OutlinedButton(onClick = onServer, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Alternative: local server mode") }
    }
}
