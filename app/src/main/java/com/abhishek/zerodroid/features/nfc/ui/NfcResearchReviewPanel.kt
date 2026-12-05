package com.abhishek.zerodroid.features.nfc.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.core.ui.zd.ZdStat
import com.abhishek.zerodroid.features.nfc.domain.NfcResearchSessions
import com.abhishek.zerodroid.features.nfc.domain.NfcResearchReview
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun NfcResearchReviewPanel(session: NfcResearchSessions.Session) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val review = remember(session) { NfcResearchReview.assess(session) }
    var expanded by remember { mutableStateOf(false) }
    var pendingReport by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val textExport = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val report = pendingReport
        pendingReport = null
        if (uri == null || report == null) { busy = false }
        else scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val stream = context.contentResolver.openOutputStream(uri) ?: throw java.io.IOException()
                    stream.use { it.write(report.toByteArray(Charsets.UTF_8)) }
                }
                message = "Text report saved."
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { message = "Export failed." }
            finally { busy = false }
        }
    }
    val jsonExport = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val report = pendingReport
        pendingReport = null
        if (uri == null || report == null) { busy = false }
        else scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val stream = context.contentResolver.openOutputStream(uri) ?: throw java.io.IOException()
                    stream.use { it.write(report.toByteArray(Charsets.UTF_8)) }
                }
                message = "JSON report saved."
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { message = "Export failed." }
            finally { busy = false }
        }
    }
    ZdCard {
        Text("RESEARCH REVIEW & REPORTS", style = ZdType.Label, color = ZdColors.Accent)
        ZdStat("Observations", review.observations.toString())
        ZdStat("Discovery consistency", review.status)
        Text(NfcResearchReview.LIMITATION, style = ZdType.Caption, color = ZdColors.Text2)
        OutlinedButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
            Text(if (expanded) "Hide review details" else "Show review details")
        }
        if (expanded) {
            review.signalingCounts.forEach { (family, count) -> ZdStat(family, "$count / ${review.observations}") }
            ZdStat("NDEF reported", review.ndefReported.toString())
            ZdStat("ISO-DEP reported", review.isoDepReported.toString())
            ZdStat("No family reported", review.noFamilyReported.toString())
            ZdStat("Changed adjacent observations", review.changedTransitions.size.toString())
            review.changedTransitions.forEach { transition ->
                val diff = transition.difference
                Text("Reading ${transition.from} → ${transition.to}", style = ZdType.Label)
                Text("Added: ${diff.added.joinToString().ifEmpty { "None" }}; missing: ${diff.removed.joinToString().ifEmpty { "None" }}", style = ZdType.Caption)
                Text("NDEF changed: ${diff.ndefChanged}; transport changed: ${diff.transportChanged}", style = ZdType.Caption)
            }
        }
        OutlinedButton(onClick = {
            pendingReport = NfcResearchReview.textReport(session)
            busy = true
            message = ""
            try { textExport.launch("zerodroid-nfc-research.txt") }
            catch (_: Exception) { pendingReport = null; busy = false; message = "Document picker unavailable." }
        }, enabled = !busy && review.observations > 0, modifier = Modifier.fillMaxWidth()) { Text("Export text report") }
        OutlinedButton(onClick = {
            pendingReport = NfcResearchReview.jsonReport(session)
            busy = true
            message = ""
            try { jsonExport.launch("zerodroid-nfc-research.json") }
            catch (_: Exception) { pendingReport = null; busy = false; message = "Document picker unavailable." }
        }, enabled = !busy && review.observations > 0, modifier = Modifier.fillMaxWidth()) { Text("Export JSON report") }
        Text("Reports contain discovery summaries only. Choose a local storage destination for offline export.", style = ZdType.Caption, color = ZdColors.Text2)
        if (message.isNotBlank()) Text(message, style = ZdType.Caption)
    }
}
