package com.abhishek.zerodroid.features.nfc.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.core.ui.zd.ZdStat
import com.abhishek.zerodroid.features.nfc.domain.NfcCapabilityAssessment
import com.abhishek.zerodroid.features.nfc.domain.NfcState
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType

@Composable
internal fun NfcCapabilityPanel(state: NfcState) {
    ZdCard {
        Text("LIVE NFC CAPABILITY CHECK", style = ZdType.Label, color = ZdColors.Accent)
        ZdStat("Phone NFC", when {
            !state.isNfcAvailable -> "Unavailable"
            !state.isNfcEnabled -> "Disabled"
            else -> "Enabled"
        })
        val tag = state.lastTag
        if (tag == null) {
            Text("No discovery result in this session. Present an authorized NFC test tag.", style = ZdType.Caption, color = ZdColors.Text2)
        } else {
            val summary = NfcCapabilityAssessment.assess(tag.techList)
            ZdStat("Last discovery · signaling", summary.families.joinToString(" · ").ifEmpty { "Not reported" })
            ZdStat("Transport", summary.transport)
            ZdStat("Data exchange", summary.ndef)
            if (summary.other > 0) ZdStat("Other unclassified labels", summary.other.toString())
            Text("This is the last Android discovery result, not confirmation that a card is still present.", style = ZdType.Caption, color = ZdColors.Text2)
        }
        Text("Technology labels do not establish card authenticity, fare-system architecture, access permissions or support for protected data. This summary issues no additional NFC commands and displays no identifiers or payloads.", style = ZdType.Caption, color = ZdColors.Text2)
    }
}
