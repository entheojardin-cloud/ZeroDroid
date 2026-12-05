package com.abhishek.zerodroid.features.nfc.ui

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.core.ui.zd.ZdStat
import com.abhishek.zerodroid.features.nfc.domain.NfcLabRecords
import com.abhishek.zerodroid.features.nfc.domain.NfcState
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType

@Composable
internal fun NfcResearchDashboard(state: NfcState) {
    val result = NfcLabRecords.reliability(state.labRun)
    ZdCard {
        Text("NFC RESEARCH DASHBOARD", style = ZdType.Label, color = ZdColors.Accent)
        ZdStat("Android NFC", when {
            !state.isNfcAvailable -> "Not reported"
            !state.isNfcEnabled -> "Disabled"
            else -> "Available"
        })
        ZdStat("Recorded lab trials", result.trials.toString())
        ZdStat("Discovery fraction", result.discoveryRate)
        ZdStat("NFC-V metadata fraction", result.metadataRate)
        ZdStat("Local experiment storage", state.labStorageStatus)
        Text("Discovery fraction includes manually reported no-discovery trials. Metadata fraction uses only detected NFC-V trials. These are descriptive fractions, not calibrated RF measurements or security ratings.", style = ZdType.Caption, color = ZdColors.Text2)
        Text("Read: physical lab and USB inventory. Hex: offline research and file tools. USB compatibility remains unverified until hardware validation.", style = ZdType.Caption, color = ZdColors.Text2)
    }
}
