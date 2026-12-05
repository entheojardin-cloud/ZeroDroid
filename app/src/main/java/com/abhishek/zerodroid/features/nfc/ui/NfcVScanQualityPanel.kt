package com.abhishek.zerodroid.features.nfc.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.core.ui.zd.ZdStat
import com.abhishek.zerodroid.features.nfc.domain.NfcVScanQuality
import com.abhishek.zerodroid.features.nfc.domain.NfcTagInfo
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType

@Composable
internal fun NfcVScanQualityPanel(history: List<NfcTagInfo>) {
    val counts = remember(history) { NfcVScanQuality.summarize(history) }
    ZdCard {
        Text("NFC-V SCAN QUALITY", style = ZdType.Label, color = ZdColors.Accent)
        ZdStat("Recorded NFC-V observations", counts.values.sum().toString())
        counts.forEach { (outcome, count) -> ZdStat(outcome.label, count.toString()) }
        Text(NfcVScanQuality.LIMITATION, style = ZdType.Caption, color = ZdColors.Text2)
        Text("For controlled hardware validation, use dedicated test tags. No extra card commands are issued by this panel.", style = ZdType.Caption, color = ZdColors.Text2)
    }
}
