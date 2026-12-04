package com.abhishek.zerodroid.features.nfc.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import com.abhishek.zerodroid.features.nfc.domain.NfcTagInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.abhishek.zerodroid.core.ui.zd.ZdButton
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.core.ui.zd.ZdChip
import com.abhishek.zerodroid.core.ui.zd.ZdFootnote
import com.abhishek.zerodroid.core.ui.zd.ZdIcons
import com.abhishek.zerodroid.core.ui.zd.ZdTextField
import com.abhishek.zerodroid.features.nfc.domain.WriteResult
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType

/** Write a Text or URL NDEF record to the last tag held to the phone. */
@Composable
fun NfcWritePanel(
    writeResult: WriteResult?,
    onWriteText: (String) -> Unit,
    onWriteUri: (String) -> Unit,
    modifier: Modifier = Modifier,
    tag: NfcTagInfo? = null,
    busy: Boolean = false,
    backupAvailable: Boolean = false,
    onRestore: () -> Unit = {}
) {
    var isUrl by rememberSaveable { mutableStateOf(true) }
    var value by rememberSaveable { mutableStateOf("") }

    var review by remember(tag?.timestamp, value, isUrl) { mutableStateOf(false) }
    var restoreReview by remember(tag?.timestamp) { mutableStateOf(false) }
    val ready = tag?.inspection?.ndefWritable == true && !busy
    if (review) AlertDialog(
        onDismissRequest = { review = false },
        title = { Text("Replace NDEF record?") },
        text = { Text("Only use a test tag you own. This replaces existing NDEF content. New record: " + value.take(500)) },
        confirmButton = { TextButton(onClick = { review = false; if (isUrl) onWriteUri(value) else onWriteText(value) }, enabled = ready) { Text("Confirm write") } },
        dismissButton = { TextButton(onClick = { review = false }) { Text("Cancel") } }
    )
    if (restoreReview) AlertDialog(
        onDismissRequest = { restoreReview = false },
        title = { Text("Restore previous NDEF message?") },
        text = { Text("Restores the previous supported message on this same tag only.") },
        confirmButton = { TextButton(onClick = { restoreReview = false; onRestore() }, enabled = ready && backupAvailable) { Text("Restore") } },
        dismissButton = { TextButton(onClick = { restoreReview = false }) { Text("Cancel") } }
    )

    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ZdCard(verticalSpacing = 12.dp) {
            Text("NFC Editor · text and web links", style = ZdType.Label, color = ZdColors.Accent)
            Text(tag?.let { "Selected: ${it.tagType} · ${it.uid.takeLast(11)}" } ?: "Tap your own formatted test tag", style = ZdType.Caption, color = ZdColors.Text2)
            Text(tag?.inspection?.ndefCapacity?.let { "NDEF capacity: $it bytes" } ?: "NDEF capacity unavailable", style = ZdType.Caption, color = ZdColors.Text2)
            Text("Record type", style = ZdType.Label, color = ZdColors.Text2)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ZdChip("URL", selected = isUrl, onClick = { isUrl = true })
                ZdChip("Text", selected = !isUrl, onClick = { isUrl = false })
            }
            ZdTextField(
                value = value,
                onValueChange = { value = it },
                label = if (isUrl) "URL" else "TEXT",
                placeholder = if (isUrl) "https://example.com" else "Hello from ZeroDroid"
            )
            Text("${value.toByteArray().size} bytes", style = ZdType.Path, color = ZdColors.Text3)
            ZdButton(
                if (busy) "Working…" else "Review write",
                onClick = { review = true },
                enabled = ready && value.isNotBlank(),
                icon = ZdIcons.Nfc,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (backupAvailable) {
            ZdButton("Restore previous NDEF", onClick = { restoreReview = true }, enabled = ready, modifier = Modifier.fillMaxWidth())
            ZdFootnote("Backup is temporary in memory and cleared when another tag is scanned or the app closes. It is not a full chip backup.")
        }
        when (writeResult) {
            WriteResult.Success -> ZdFootnote("Written and verified by reading back the NDEF message.", icon = ZdIcons.Check)
            is WriteResult.Error -> ZdFootnote(writeResult.message, icon = ZdIcons.Warning)
            null -> ZdFootnote("Hold a writable NDEF-formatted test tag steady. Unformatted or protected tags are not edited.")
        }
    }
}
