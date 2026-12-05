package com.abhishek.zerodroid.features.nfc.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.unit.dp
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.features.nfc.domain.BinaryAnalysis
import com.abhishek.zerodroid.features.nfc.domain.HexExplorer
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun BinaryAnalysisPanel(data: ByteArray, selected: Int?, onJump: (Int) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember(data) { mutableStateOf("") }
    var hexMode by remember(data) { mutableStateOf(false) }
    var matches by remember(data) { mutableStateOf<BinaryAnalysis.Matches?>(null) }
    var other by remember(data) { mutableStateOf<ByteArray?>(null) }
    var status by remember(data) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val counts = remember(data) { BinaryAnalysis.frequencies(data) }
    val top = remember(data) { counts.indices.filter { counts[it] > 0 }.sortedByDescending { counts[it] }.take(8) }
    val comparison = remember(data, other) { other?.let { BinaryAnalysis.compare(data, it) } }
    val entropy = remember(data) { BinaryAnalysis.entropyLabel(data) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                try {
                    other = withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openInputStream(uri) ?: throw java.io.IOException()
                        stream.use { HexExplorer.read(it) }
                    }
                    status = "Comparison file loaded."
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) { status = "Could not read comparison file (64 KiB limit)." }
                finally { busy = false }
            }
        }
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            val report = BinaryAnalysis.report(data, other)
            busy = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openOutputStream(uri) ?: throw java.io.IOException()
                        stream.use { it.write(report.toByteArray(Charsets.UTF_8)) }
                    }
                    status = "Report saved to selected document."
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) { status = "Report could not be saved." }
                finally { busy = false }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ZdCard {
            Text("BINARY ANALYSIS LAB", style = ZdType.Label, color = ZdColors.Accent)
            Text("Local files and synthetic samples only. No tag operations.", style = ZdType.Caption, color = ZdColors.Text2)
            Text("PATTERN SEARCH", style = ZdType.Label, color = ZdColors.Accent)
            OutlinedButton(onClick = { hexMode = !hexMode; matches = null; status = "" }, enabled = !busy) {
                Text(if (hexMode) "Mode: hex bytes" else "Mode: ASCII text")
            }
            OutlinedTextField(value = query, onValueChange = { query = it.take(512); matches = null; status = "" },
                label = { Text(if (hexMode) "Example: 41 42" else "Example: LAB") },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(onClick = {
                val pattern = BinaryAnalysis.pattern(query, hexMode)
                if (pattern == null) { status = "Invalid pattern (1–128 bytes)."; matches = null }
                else { matches = BinaryAnalysis.search(data, pattern); status = "" }
            }, enabled = !busy && query.isNotEmpty()) { Text("Find matches") }
            matches?.let { result ->
                Text("${result.count} matches · showing up to ${BinaryAnalysis.MAX_RESULTS}", style = ZdType.Caption)
                result.offsets.forEach { offset ->
                    TextButton(onClick = { onJump(offset) }) { Text("Go to 0x${HexExplorer.offset(offset)}") }
                }
            }
        }
        ZdCard {
            Text("BYTE DISTRIBUTION", style = ZdType.Label, color = ZdColors.Accent)
            Text("Shannon entropy: $entropy / 8 bits per byte", style = ZdType.BodySmall)
            Text("Most frequent bytes (up to eight)", style = ZdType.Caption)
            top.forEach { byte ->
                val n = counts[byte]
                Text("0x${HexExplorer.hex(byte)}: $n · ${(n * 100.0 / data.size).toInt()}%", style = ZdType.Caption)
            }
            Text("Entropy describes variation; it cannot prove encryption.", style = ZdType.Caption, color = ZdColors.Text2)
        }
        selected?.let { index ->
            ZdCard {
                Text("UNSIGNED VALUES AT 0x${HexExplorer.offset(index)}", style = ZdType.Label, color = ZdColors.Accent)
                listOf(1, 2, 4).forEach { width ->
                    val big = BinaryAnalysis.unsigned(data, index, width, false)
                    val little = BinaryAnalysis.unsigned(data, index, width, true)
                    Text("${width * 8}-bit · BE: ${big ?: "—"} · LE: ${little ?: "—"}", style = ZdType.BodySmall)
                }
                Text("BE reads most significant byte first; LE reads least significant byte first.", style = ZdType.Caption, color = ZdColors.Text2)
            }
        }
        ZdCard {
            Text("FILE COMPARISON", style = ZdType.Label, color = ZdColors.Accent)
            OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }, enabled = !busy) { Text("Open second file (64 KiB)") }
            OutlinedButton(onClick = { other = BinaryAnalysis.sampleVariant(); status = "Synthetic variant loaded." }, enabled = !busy) { Text("Load synthetic variant") }
            comparison?.let { result ->
                Text("${other?.size ?: 0} comparison bytes · ${result.count} differing offsets", style = ZdType.BodySmall)
                Text("Showing first ${result.differences.size} differences; — means absent.", style = ZdType.Caption)
                result.differences.forEach { diff ->
                    val a = diff.left?.let { HexExplorer.hex(it) } ?: "—"
                    val b = diff.right?.let { HexExplorer.hex(it) } ?: "—"
                    TextButton(onClick = { if (diff.offset in data.indices) onJump(diff.offset) }, enabled = diff.offset in data.indices) {
                        Text("0x${HexExplorer.offset(diff.offset)}: $a → $b")
                    }
                }
                OutlinedButton(onClick = { other = null; status = "" }, enabled = !busy) { Text("Clear comparison") }
            }
        }
        ZdCard {
            Text("PRACTICE & REPORT", style = ZdType.Label, color = ZdColors.Accent)
            Text("Load the primary synthetic sample above. Find LAB, inspect its bytes, then load the synthetic variant. Compare offset zero and review the entropy.", style = ZdType.Caption)
            Text("Export contains hashes, sizes, byte counts and comparison totals, not raw file contents.", style = ZdType.Caption)
            OutlinedButton(onClick = { export.launch("zerodroid-binary-report.txt") }, enabled = !busy) { Text("Export local report") }
            if (status.isNotBlank()) Text(status, style = ZdType.Caption, color = ZdColors.Text2)
        }
    }
}
