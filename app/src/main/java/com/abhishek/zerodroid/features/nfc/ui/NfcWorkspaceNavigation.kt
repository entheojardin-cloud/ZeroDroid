package com.abhishek.zerodroid.features.nfc.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.core.ui.zd.ZdStat
import com.abhishek.zerodroid.features.nfc.domain.NfcWorkspace
import com.abhishek.zerodroid.features.nfc.domain.NfcState
import com.abhishek.zerodroid.features.nfc.domain.NfcProtocolLabels
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType

@Composable
internal fun NfcWorkspaceNavigation(state: NfcState, section: NfcWorkspace.Section,
    onSelect: (NfcWorkspace.Section) -> Unit) {
    val live = state.isNfcAvailable && state.isNfcEnabled
    ZdCard {
        Text(if (section == NfcWorkspace.Section.HOME) "NFC WORKSPACE" else section.label,
            style = ZdType.Heading, color = ZdColors.Text)
        Text(section.detail, style = ZdType.Caption, color = ZdColors.Text2)
        if (section != NfcWorkspace.Section.HOME) {
            OutlinedButton(onClick = { onSelect(NfcWorkspace.Section.HOME) }, modifier = Modifier.fillMaxWidth()) {
                Text("← Back to NFC overview")
            }
        } else {
            Text("1. Scan a tag. 2. Review the result. 3. Save a summary or run controlled experiments.",
                style = ZdType.BodySmall, color = ZdColors.Text2)
            if (!live) Text("NFC is unavailable or off. Your notebooks, USB tools and file analysis still work.",
                style = ZdType.Caption, color = ZdColors.Text2)
            NfcWorkspace.available(live).filter { it != NfcWorkspace.Section.HOME }.forEach { target ->
                OutlinedButton(onClick = { onSelect(target) }, modifier = Modifier.fillMaxWidth()) { Text(target.label) }
                Text(target.detail, style = ZdType.Caption, color = ZdColors.Text2)
            }
        }
        if (section == NfcWorkspace.Section.SESSIONS && live) {
            OutlinedButton(onClick = { onSelect(NfcWorkspace.Section.SCAN) }, modifier = Modifier.fillMaxWidth()) {
                Text("Return to scan")
            }
        }
        if (section == NfcWorkspace.Section.LAB) {
            OutlinedButton(onClick = { onSelect(NfcWorkspace.Section.SESSIONS) }, modifier = Modifier.fillMaxWidth()) {
                Text("Open research notebooks")
            }
        }
        state.researchTechnologies?.let { techs ->
            ZdStat("Latest physical discovery", NfcProtocolLabels.describe(techs).joinToString(" · ").ifEmpty { "No standard family reported" })
            Text("Only technology labels are shared with notebooks. No UID, tag content or memory is passed between tools.",
                style = ZdType.Caption, color = ZdColors.Text2)
            if (section == NfcWorkspace.Section.SCAN) {
                OutlinedButton(onClick = { onSelect(NfcWorkspace.Section.SESSIONS) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Open notebook with latest summary")
                }
            }
        }
    }
}
