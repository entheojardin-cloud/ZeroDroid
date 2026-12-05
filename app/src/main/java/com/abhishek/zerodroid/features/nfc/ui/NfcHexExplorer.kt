package com.abhishek.zerodroid.features.nfc.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.features.nfc.domain.HexExplorer
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun NfcHexExplorer() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var data by remember { mutableStateOf(ByteArray(0)) }
    var source by remember { mutableStateOf("No file selected") }
    var page by remember { mutableStateOf(0) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var offsetInput by remember(data) { mutableStateOf("") }
    var offsetError by remember(data) { mutableStateOf(false) }
    val fingerprint = remember(data) { if (data.isNotEmpty()) HexExplorer.sha256(data) else null }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            busy = true
            error = null
            scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openInputStream(uri)
                            ?: throw java.io.IOException("Cannot open document")
                        stream.use { HexExplorer.read(it) }
                    }
                    data = bytes
                    source = "Local file"
                    page = 0
                    selected = if (bytes.isNotEmpty()) 0 else null
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    error = if (e is IllegalArgumentException) "File exceeds 64 KiB." else "Unable to read file."
                } finally {
                    busy = false
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NfcHelpCard("How to use file analysis", "Open a local file you are authorized to inspect, or load a fictional sample. Hexadecimal shows byte values; ASCII shows printable characters. A SHA-256 fingerprint can detect file changes. This workspace does not import live card contents automatically.")
        TransitResearchPanel()
        ZdCard {
            Text("HEX EXPLORER · READ ONLY", style = ZdType.Label, color = ZdColors.Accent)
            Text("Inspect your own files or synthetic laboratory data. No tags or input files are modified. Analysis data stays in memory unless you explicitly export a report.", style = ZdType.Caption, color = ZdColors.Text2)
            Button(onClick = { picker.launch(arrayOf("*/*")) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(if (busy) "Reading…" else "Open local file (up to 64 KiB)")
            }
            OutlinedButton(onClick = {
                data = HexExplorer.sample()
                source = "Synthetic laboratory sample"
                page = 0
                selected = 0
                error = null
            }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Load sample") }
            OutlinedButton(onClick = {
                data = ByteArray(0)
                source = "No file selected"
                page = 0
                selected = null
                error = null
            }, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("Clear") }
            error?.let { Text(it, color = ZdColors.Critical, style = ZdType.Caption) }
            Text("$source · ${data.size} bytes", color = ZdColors.Text2, style = ZdType.Caption)
            fingerprint?.let {
                Text("SHA-256 · local file fingerprint", style = ZdType.Label, color = ZdColors.Accent)
                Text(it, fontFamily = FontFamily.Monospace, style = ZdType.Caption, color = ZdColors.Text)
            }
        }
        NfcLearningPanel(enabled = !busy, onLoadSample = { bytes ->
            data = bytes
            source = "Synthetic NDEF text sample"
            page = 0
            selected = 0
            error = null
        })
        if (data.isNotEmpty()) {
            ZdCard {
                Text("Page ${page + 1} / ${HexExplorer.pages(data)}", style = ZdType.Label, color = ZdColors.Text)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { page--; selected = page * HexExplorer.PAGE_BYTES }, enabled = page > 0 && !busy) { Text("Previous") }
                    OutlinedButton(onClick = { page++; selected = page * HexExplorer.PAGE_BYTES }, enabled = page + 1 < HexExplorer.pages(data) && !busy) { Text("Next") }
                }
                OutlinedTextField(
                    value = offsetInput,
                    onValueChange = { offsetInput = it; offsetError = false },
                    label = { Text("Offset (decimal or 0x hex)") },
                    singleLine = true,
                    isError = offsetError,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(onClick = {
                    val target = HexExplorer.parseOffset(offsetInput, data.size)
                    if (target == null) {
                        offsetError = true
                    } else {
                        page = target / HexExplorer.PAGE_BYTES
                        selected = target
                        offsetError = false
                    }
                }, enabled = !busy && offsetInput.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                    Text("Jump to offset")
                }
                if (offsetError) {
                    Text("Enter an offset from 0 to ${data.lastIndex} (inclusive).",
                        style = ZdType.Caption, color = ZdColors.Critical)
                }
                Column(Modifier.horizontalScroll(rememberScrollState())) {
                    HexExplorer.rows(data, page).forEach { row ->
                        Text("0x${HexExplorer.offset(row.offset)}  ${row.ascii}", style = ZdType.Caption, color = ZdColors.Text2, fontFamily = FontFamily.Monospace)
                        Row {
                            row.bytes.forEachIndexed { index, byte ->
                                TextButton(onClick = { selected = row.offset + index }, modifier = Modifier.padding(0.dp)) {
                                    Text(HexExplorer.hex(byte), color = if (selected == row.offset + index) ZdColors.Accent else ZdColors.Text, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }
                }
            }
            BinaryAnalysisPanel(data = data, selected = selected, onJump = { target ->
                page = target / HexExplorer.PAGE_BYTES
                selected = target
            })
            selected?.takeIf { it in data.indices }?.let { index ->
                val value = data[index].toInt() and 255
                ZdCard {
                    Text("SELECTED BYTE · 0x${HexExplorer.offset(index)}", style = ZdType.Label, color = ZdColors.Accent)
                    Text("Hex: 0x${HexExplorer.hex(value)}   Decimal: $value", style = ZdType.BodySmall, color = ZdColors.Text)
                    Text("Binary: ${HexExplorer.binary(value)}   ASCII: ${HexExplorer.printable(value)}", style = ZdType.BodySmall, color = ZdColors.Text)
                }
            }
        }
    }
}
