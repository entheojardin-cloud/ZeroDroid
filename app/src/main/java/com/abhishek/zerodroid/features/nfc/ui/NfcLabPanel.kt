package com.abhishek.zerodroid.features.nfc.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.core.ui.zd.ZdStat
import com.abhishek.zerodroid.features.nfc.domain.NfcLabExperiments
import com.abhishek.zerodroid.features.nfc.domain.NfcLabRun
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun NfcLabPanel(run: NfcLabRun, onArm: () -> Unit, onNoObservation: () -> Unit,
    onCancel: () -> Unit, onReset: () -> Unit, storageStatus: String, storageBlocked: Boolean,
    onRetrySave: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var expanded by rememberSaveable { mutableStateOf(true) }
    var authorized by rememberSaveable { mutableStateOf(false) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    var exerciseRun by rememberSaveable { mutableStateOf(false) }
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by rememberSaveable { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val report = pending
        pending = null
        if (uri == null || report == null) { busy = false }
        else scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val stream = context.contentResolver.openOutputStream(uri, "wt") ?: throw java.io.IOException()
                    stream.use { it.write(report.toByteArray(Charsets.UTF_8)) }
                }
                message = "Laboratory report saved."
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { message = "Export failed." }
            finally { busy = false }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ZdCard {
            Text("NFC PHYSICAL LAB", style = ZdType.Label, color = ZdColors.Accent)
            Text("Repeatable discovery experiments on dedicated test tags. No new NFC commands are introduced.", style = ZdType.Caption, color = ZdColors.Text2)
            OutlinedButton(onClick = {
                expanded = !expanded
                if (!expanded) onCancel()
            }, modifier = Modifier.fillMaxWidth()) { Text(if (expanded) "Close physical lab" else "Open physical lab") }
        }
        if (expanded) {
            ZdCard {
                Text("01 · EXPERIMENT SETUP", style = ZdType.Label, color = ZdColors.Accent)
                Text("Use a dedicated, non-operational NFC laboratory tag. Keep the phone, tag and test conditions consistent. Remove the tag between trials.", style = ZdType.BodySmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = authorized, onCheckedChange = { authorized = it; if (!it) onCancel() })
                    Text("I am using a dedicated authorized test tag.", style = ZdType.Caption)
                }
                Text("02 · RECORD ONE TRIAL", style = ZdType.Label, color = ZdColors.Accent)
                ZdStat("Trial count", "${run.trials.size} / ${NfcLabExperiments.MAX_TRIALS}")
                Text(when {
                    storageBlocked -> "Local records are unreadable. Reset the lab to continue."
                    run.armed -> "Ready for a new tap. Present your test tag now."
                    !authorized -> "Confirm the test-tag checkbox before starting."
                    run.trials.size >= NfcLabExperiments.MAX_TRIALS -> "Trial limit reached. Export your results before resetting."
                    else -> "Start a trial, then present your test tag."
                }, style = ZdType.BodySmall)
                OutlinedButton(onClick = onArm, enabled = authorized && !storageBlocked && !run.armed && run.trials.size < NfcLabExperiments.MAX_TRIALS, modifier = Modifier.fillMaxWidth()) { Text("Start next trial") }
                OutlinedButton(onClick = onNoObservation, enabled = run.armed, modifier = Modifier.fillMaxWidth()) { Text("No tag detected — record result") }
                OutlinedButton(onClick = onCancel, enabled = run.armed, modifier = Modifier.fillMaxWidth()) { Text("Cancel trial") }
                Text("Only a new hardware discovery is recorded automatically. No-discovery entries are your manual observations, not measured timeouts.", style = ZdType.Caption, color = ZdColors.Text2)
            }
            ZdCard {
                Text("03 · RESULTS", style = ZdType.Label, color = ZdColors.Accent)
                if (run.trials.isEmpty()) Text("No completed experiments yet.", style = ZdType.Caption)
                NfcLabExperiments.counts(run).filterValues { it > 0 }.forEach { (outcome, count) -> ZdStat(outcome.label, count.toString()) }
                run.trials.forEachIndexed { i, outcome -> Text("${i + 1}. ${outcome.label}", style = ZdType.Caption) }
                Text(NfcLabExperiments.LIMITATION, style = ZdType.Caption, color = ZdColors.Text2)
                OutlinedButton(onClick = {
                    pending = NfcLabExperiments.report(run)
                    busy = true
                    message = ""
                    try { picker.launch("zerodroid-physical-nfc-lab.txt") }
                    catch (_: Exception) { pending = null; busy = false; message = "Document picker unavailable." }
                }, enabled = !busy && !run.armed && run.trials.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Export lab report") }
                OutlinedButton(onClick = {
                    if (confirmReset) { onReset(); confirmReset = false } else confirmReset = true
                }, enabled = storageBlocked || run.trials.isNotEmpty() || run.armed, modifier = Modifier.fillMaxWidth()) { Text(if (confirmReset) "Confirm reset" else "Reset lab") }
                if (confirmReset) OutlinedButton(onClick = { confirmReset = false }) { Text("Cancel reset") }
                ZdStat("Experiment storage", storageStatus)
                if (!storageBlocked && storageStatus.startsWith("Save failed")) {
                    OutlinedButton(onClick = onRetrySave) { Text("Retry local save") }
                }
                Text("Completed trial outcomes are saved locally. A pending trial is not restored after restart. Export a separate copy if needed.", style = ZdType.Caption)
                if (message.isNotBlank()) Text(message, style = ZdType.Caption)
            }
            ZdCard {
                Text("04 · OFFLINE INTEGRITY EXERCISE", style = ZdType.Label, color = ZdColors.Accent)
                Text("Verify a fixed fictional text sample against its SHA-256 reference and compare it with a changed sample. This demonstrates file integrity, not card authentication.", style = ZdType.BodySmall)
                OutlinedButton(onClick = { exerciseRun = true }, modifier = Modifier.fillMaxWidth()) { Text("Run integrity exercise") }
                if (exerciseRun) {
                    val result = NfcLabExperiments.integrityExercise()
                    ZdStat("Unchanged sample", if (result.unchangedMatches) "Matches reference" else "Mismatch")
                    ZdStat("Changed sample", if (result.changedMatches) "Unexpected match" else "Mismatch detected")
                }
            }
        }
    }
}
