package com.abhishek.zerodroid.features.nfc.ui

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.usb.UsbManager
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.abhishek.zerodroid.core.ui.zd.ZdButton
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.core.ui.zd.ZdStat
import com.abhishek.zerodroid.features.nfc.domain.ExternalReaderAssessment
import com.abhishek.zerodroid.features.nfc.domain.NfcLabRecords
import com.abhishek.zerodroid.features.nfc.data.NfcLocalRecordStore
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType

private data class ReaderDescriptor(
    val id: String, val kind: ExternalReaderAssessment.Kind,
    val interfaces: Int, val permission: Boolean,
    val inventory: ExternalReaderAssessment.Inventory
)

private data class ReaderSnapshot(
    val host: Boolean, val devices: List<ReaderDescriptor>, val error: Boolean = false
)

/** Enumerate descriptors only: no opening, claiming interfaces, transfers or card commands. */
private fun scanReaders(context: Context): ReaderSnapshot {
    val host = context.packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST)
    val manager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
        ?: return ReaderSnapshot(host, emptyList(), true)
    return try {
        val devices = manager.deviceList.values.sortedBy { it.deviceId }.map { device ->
            val shapes = (0 until device.interfaceCount).map { index ->
                val iface = device.getInterface(index)
                ExternalReaderAssessment.InterfaceShape(iface.interfaceClass, iface.endpointCount)
            }
            val classes = shapes.map { it.interfaceClass }
            ReaderDescriptor(
                id = ExternalReaderAssessment.hexId(device.vendorId) + ":" +
                    ExternalReaderAssessment.hexId(device.productId),
                kind = ExternalReaderAssessment.classify(device.deviceClass, classes),
                interfaces = device.interfaceCount,
                permission = manager.hasPermission(device),
                inventory = ExternalReaderAssessment.inventory(shapes)
            )
        }
        ReaderSnapshot(host, devices)
    } catch (_: SecurityException) {
        ReaderSnapshot(host, emptyList(), true)
    } catch (_: IllegalArgumentException) {
        ReaderSnapshot(host, emptyList(), true)
    }
}

@Composable
internal fun ExternalReaderPanel() {
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf(scanReaders(context)) }
    val store = remember(context) { NfcLocalRecordStore(context, "nfc-usb-inventory-v1.txt") }
    val loaded = remember(store) { runCatching { store.read()?.let(NfcLabRecords::decodeHardware) ?: emptyList() } }
    var records by remember(store) { mutableStateOf(loaded.getOrDefault(emptyList())) }
    var blocked by remember(store) { mutableStateOf(loaded.isFailure) }
    var message by remember(store) { mutableStateOf(if (loaded.isFailure) "Inventory unreadable. Reset to clear it." else "") }
    var confirmClear by remember { mutableStateOf(false) }
    var showDetails by remember { mutableStateOf(false) }
    ZdCard {
        Text("EXTERNAL NFC READER CHECK", style = ZdType.Label, color = ZdColors.Accent)
        Text("Connect a compatible USB device, refresh, and review whether Android sees it.", style = ZdType.BodySmall)
        ZdStat("USB host / OTG", if (snapshot.host) "Reported by Android" else "Not reported")
        ZdButton("Refresh USB devices", onClick = { snapshot = scanReaders(context) })
        if (snapshot.error) {
            Text("USB enumeration unavailable. Reconnect the device and refresh.", style = ZdType.Caption, color = ZdColors.Text2)
        } else {
            ZdStat("USB devices at last refresh", snapshot.devices.size.toString())
            if (snapshot.devices.isEmpty()) {
                Text("Connect an external reader using a compatible USB OTG adapter, then refresh.", style = ZdType.Caption, color = ZdColors.Text2)
            }
            if (snapshot.devices.isNotEmpty()) ZdButton(if (showDetails) "Hide technical details" else "Show technical details", onClick = { showDetails = !showDetails })
            snapshot.devices.forEach { device ->
                ZdStat("USB VID:PID", device.id)
                ZdStat("Descriptor classification", device.kind.label)
                if (showDetails) {
                ZdStat("Interfaces", device.interfaces.toString())
                ZdStat("Smart-card class interfaces", device.inventory.smartCardInterfaces.toString())
                ZdStat("Vendor-specific interfaces", device.inventory.vendorInterfaces.toString())
                ZdStat("Advertised endpoints", device.inventory.totalEndpoints.toString())
                }
                ZdStat("Driver status", "Not validated")
                ZdStat("USB access permission", if (device.permission) "Granted" else "Not granted")
            }
        }
        Text("LOCAL HARDWARE INVENTORY", style = ZdType.Label, color = ZdColors.Accent)
        ZdStat("Observed device models", "${records.size} / ${NfcLabRecords.MAX_HARDWARE}")
        ZdButton("Save observed USB models", onClick = {
            val observed = snapshot.devices.mapNotNull {
                runCatching { NfcLabRecords.Hardware(it.id, it.kind, it.interfaces, it.inventory.totalEndpoints) }.getOrNull()
            }
            val next = NfcLabRecords.merge(records, observed)
            if (store.save(NfcLabRecords.encodeHardware(next))) {
                records = next
                message = "Inventory saved."
            } else message = "Save failed; previous inventory retained."
        }, enabled = !blocked && !snapshot.error && snapshot.devices.isNotEmpty())
        records.forEach { record ->
            ZdStat(record.id, record.kind.label)
            Text("${record.interfaces} interfaces · ${record.endpoints} endpoints · driver unverified", style = ZdType.Caption)
        }
        ZdButton(if (confirmClear) "Confirm clear inventory" else "Clear saved inventory", onClick = {
            if (!confirmClear) confirmClear = true
            else {
                if (store.save(NfcLabRecords.encodeHardware(emptyList()))) {
                    records = emptyList()
                    blocked = false
                    message = "Inventory cleared."
                } else message = "Clear failed."
                confirmClear = false
            }
        }, enabled = records.isNotEmpty() || blocked)
        if (confirmClear) ZdButton("Cancel clear", onClick = { confirmClear = false })
        if (message.isNotBlank()) Text(message, style = ZdType.Caption)
        Text("Inventory contains observed model codes only, not serial numbers or confirmed compatibility.", style = ZdType.Caption, color = ZdColors.Text2)
        Text("USB discovery is not a driver or a card-reading test. A smart-card interface may be contact-only. Descriptor counts are not proof of a usable driver or contactless support. No permissions are requested and no card commands are sent. Refresh after connecting or disconnecting a device.", style = ZdType.Caption, color = ZdColors.Text2)
    }
}
