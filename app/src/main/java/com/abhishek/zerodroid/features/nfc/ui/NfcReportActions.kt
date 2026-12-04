package com.abhishek.zerodroid.features.nfc.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.abhishek.zerodroid.core.ui.zd.ZdButton
import com.abhishek.zerodroid.core.ui.zd.ZdButtonVariant
import com.abhishek.zerodroid.features.nfc.domain.NfcInspectionReport
import com.abhishek.zerodroid.features.nfc.domain.NfcTagInfo
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun NfcReportActions(tag: NfcTagInfo) =
    NfcReportActions(listOf(tag), history = false)

@Composable
internal fun NfcReportActions(tags: List<NfcTagInfo>, history: Boolean) {
    if (tags.isEmpty()) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var writing by rememberSaveable { mutableStateOf(false) }

    fun save(uri: android.net.Uri?) {
        val report = pending
        pending = null
        if (uri == null || report == null) return
        writing = true
        scope.launch {
            val success = withContext(Dispatchers.IO) {
                runCatching {
                    requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use {
                        it.write(report.toByteArray(Charsets.UTF_8))
                    }
                }.isSuccess
            }
            writing = false
            message = if (success) "Report saved." else "Could not save report."
        }
    }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { save(it) }
    val json = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { save(it) }

    if (history) Text("Export ${tags.size} scan reports from the current history.", style = ZdType.Label, color = ZdColors.Text)
    Text("Export diagnostic metadata only. UID, NDEF payloads and memory contents are omitted.", style = ZdType.Caption, color = ZdColors.Text2)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ZdButton("Save CSV", onClick = {
            pending = NfcInspectionReport.historyCsv(tags)
            message = null
            csv.launch(if (history) "zerodroid-nfc-history.csv" else "zerodroid-nfc-report.csv")
        }, enabled = pending == null && !writing, variant = ZdButtonVariant.Secondary, modifier = Modifier.weight(1f))
        ZdButton("Save JSON", onClick = {
            pending = if (history) NfcInspectionReport.historyJson(tags) else NfcInspectionReport.json(tags.first())
            message = null
            json.launch(if (history) "zerodroid-nfc-history.json" else "zerodroid-nfc-report.json")
        }, enabled = pending == null && !writing, variant = ZdButtonVariant.Secondary, modifier = Modifier.weight(1f))
    }
    message?.let { Text(it, style = ZdType.Caption, color = ZdColors.Text2) }
}
