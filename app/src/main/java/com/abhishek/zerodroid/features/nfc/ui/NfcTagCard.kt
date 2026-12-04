package com.abhishek.zerodroid.features.nfc.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.core.ui.zd.ZdDivider
import com.abhishek.zerodroid.core.ui.zd.ZdStat
import com.abhishek.zerodroid.core.ui.zd.ZdTag
import com.abhishek.zerodroid.features.nfc.domain.NfcTagInfo
import com.abhishek.zerodroid.features.nfc.domain.NfcProtocolLabels
import com.abhishek.zerodroid.features.nfc.domain.NfcVChipProfile
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType

@Composable
fun NfcTagCard(
    tag: NfcTagInfo,
    modifier: Modifier = Modifier,
    showExport: Boolean = false
) {
    ZdCard(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(tag.tagType, style = ZdType.Heading, color = ZdColors.Text, modifier = Modifier.weight(1f))
            if (tag.ndefMessages.isNotEmpty()) ZdTag("NDEF", color = ZdColors.Accent, background = ZdColors.AccentBg, border = ZdColors.AccentBorder)
        }
        ZdStat("UID", tag.uid)
        Row {
            ZdStat("ATQA · SAK", "${tag.atqa ?: "—"} · ${tag.sak ?: "—"}", Modifier.weight(1f))
            ZdStat("Tech", tag.techList.joinToString(" · ") { it.substringAfterLast('.') }, Modifier.weight(1.4f))
        }
        val info = tag.inspection
        ZdDivider()
        Text("Read-only inspection · 13.56 MHz", style = ZdType.Label, color = ZdColors.Accent)
        ZdStat("UID length", "${tag.uid.split(":").count { it.isNotBlank() } * 8} bits")
        val protocols = NfcProtocolLabels.describe(tag.techList)
        if (protocols.isNotEmpty()) ZdStat("Detected protocols", protocols.joinToString(" · "))
        val protocol = info.protocol
        if (tag.techList.any { it.endsWith("NfcB") }) {
            ZdStat("NFC-B application data", protocol.nfcBApplicationData ?: "Not reported")
            ZdStat("NFC-B protocol info", protocol.nfcBProtocolInfo ?: "Not reported")
        }
        if (tag.techList.any { it.endsWith("NfcF") }) {
            ZdStat("FeliCa system code", protocol.felicaSystemCode ?: "Not reported")
            ZdStat("FeliCa manufacturer bytes (PMm)", protocol.felicaManufacturerBytes ?: "Not reported")
        }
        if (tag.techList.any { it.endsWith("IsoDep") }) {
            protocol.isoDepHistoricalBytes?.let { ZdStat("ISO-DEP historical bytes", it) }
            protocol.isoDepHigherLayerResponse?.let { ZdStat("ISO-DEP higher-layer response", it) }
            ZdStat("Phone transceive limit", protocol.isoDepMaxTransceiveBytes?.let { "$it bytes" } ?: "Not reported")
            ZdStat("Phone extended APDU support", when (protocol.isoDepExtendedApdu) {
                true -> "Yes"
                false -> "No"
                null -> "Not reported"
            })
            Text("Adapter limits are not tag memory capacity. Discovery is not proof of access to protected data.", style = ZdType.Caption, color = ZdColors.Text2)
        }
        if (tag.techList.any { it.endsWith("NfcBarcode") }) {
            ZdStat("NFC barcode type", protocol.barcodeType ?: "Not reported")
        }
        info.normalizedUid?.let { ZdStat("ISO 15693 UID", it) }
        info.manufacturerCode?.let { ZdStat("Manufacturer", "${info.manufacturer ?: "Unknown"} · 0x$it (UID-derived)") }
        info.productCode?.let { ZdStat("Product code", "0x$it · exact chip not verified") }
        info.dsfid?.let { ZdStat("Discovery DSFID", "0x$it") }
        info.responseFlags?.let { ZdStat("Discovery response flags", "0x$it") }
        NfcVChipProfile.identify(info)?.let { ZdStat("Likely chip", it) }
        if (NfcVChipProfile.isLikelySlix2(info)) ZdStat("User memory / reserved", "316 bytes / block 79 counter")
        info.systemInfoStatus?.let { ZdStat("NFC-V system information", it) }
        info.systemInfo?.let { system ->
            system.afi?.let { ZdStat("AFI", "0x%02X".format(it)) }
            system.dsfid?.let { ZdStat("System DSFID", "0x%02X".format(it)) }
            system.icReference?.let { ZdStat("IC reference", "0x%02X".format(it)) }
            system.blockCount?.let { ZdStat("Memory blocks", it.toString()) }
            system.blockSize?.let { ZdStat("Block size", "$it bytes") }
            system.memoryBytes?.let { ZdStat("Reported block memory", "$it bytes") }
            Text("Reported geometry is not proof of writable space or unlocked blocks.", style = ZdType.Caption, color = ZdColors.Text2)
        }
        if (info.blockLocks.isNotEmpty()) NfcBlockLockMap(info)
        info.ndefCapacity?.let { ZdStat("NDEF capacity", "$it bytes") }
        info.ndefWritable?.let { ZdStat("NDEF writable", if (it) "Yes" else "No") }
        if (info.ndefCapacity == null && tag.techList.any { it.endsWith("NdefFormatable") }) {
            Text("Potentially NDEF formattable; capacity and protection not verified.", style = ZdType.Caption, color = ZdColors.Text2)
        }
        info.ndefPreviewHex?.let { hex ->
            ZdStat("NDEF bytes", "${info.ndefByteCount ?: 0} bytes · first 128 shown")
            Text(hex, style = ZdType.BodySmall, color = ZdColors.Text)
            Text(info.ndefPreviewAscii.orEmpty(), style = ZdType.BodySmall, color = ZdColors.Text2)
        }
        if (showExport) {
            ZdDivider()
            NfcReportActions(tag)
        }
        if (tag.ndefMessages.isNotEmpty()) {
            ZdDivider()
            Text("Records · ${tag.ndefMessages.size}", style = ZdType.Label, color = ZdColors.Text2)
            tag.ndefMessages.forEach { content ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ZdTag(content.type.name)
                    Text(content.payload, style = ZdType.BodySmall, color = ZdColors.Text, maxLines = 3, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
