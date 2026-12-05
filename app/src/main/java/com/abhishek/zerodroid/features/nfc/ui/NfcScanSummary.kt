package com.abhishek.zerodroid.features.nfc.ui

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.core.ui.zd.ZdStat
import com.abhishek.zerodroid.features.nfc.domain.NfcPlainLanguage
import com.abhishek.zerodroid.features.nfc.domain.NfcProtocolLabels
import com.abhishek.zerodroid.features.nfc.domain.NfcTagInfo
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType

@Composable
internal fun NfcScanSummary(tag: NfcTagInfo) {
    var expanded by rememberSaveable(tag.timestamp) { mutableStateOf(false) }
    val info = tag.inspection
    ZdCard {
        Text("SCAN RESULT", style = ZdType.Label, color = ZdColors.Accent)
        ZdStat("Detected technology", NfcProtocolLabels.describe(tag.techList).joinToString(" · ").ifEmpty { "Not identified" })
        Text(NfcPlainLanguage.familyExplanation(tag.techList), style = ZdType.BodySmall, color = ZdColors.Text2)
        ZdStat("Manufacturer estimate", info.manufacturer ?: "Not identified")
        if (tag.techList.any { it.substringAfterLast('.') == "NfcV" }) {
            Text(NfcPlainLanguage.systemInfoMessage(info.systemInfoStatus, info.systemInfo != null),
                style = ZdType.BodySmall, color = ZdColors.Text2)
        }
        Text("This is the most recent result, not proof that a tag is still present.", style = ZdType.Caption)
        NfcReportActions(tag)
        TextButton(onClick = { expanded = !expanded }) {
            Text(if (expanded) "Hide technical details" else "Show technical details", color = ZdColors.Accent)
        }
    }
    if (expanded) NfcTagCard(tag, showExport = false)
}
