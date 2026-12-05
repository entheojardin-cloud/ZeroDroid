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
    ZdCard {
        Text("EXTERNAL NFC READER CHECK", style = ZdType.Label, color = ZdColors.Accent)
        ZdStat("USB host / OTG", if (snapshot.host) "Reported by Android" else "Not reported")
        ZdButton("Refresh USB devices", onClick = { snapshot = scanReaders(context) })
        if (snapshot.error) {
            Text("USB enumeration unavailable. Reconnect the device and refresh.", style = ZdType.Caption, color = ZdColors.Text2)
        } else {
            ZdStat("USB devices at last refresh", snapshot.devices.size.toString())
            if (snapshot.devices.isEmpty()) {
                Text("Connect an external reader using a compatible USB OTG adapter, then refresh.", style = ZdType.Caption, color = ZdColors.Text2)
            }
            snapshot.devices.forEach { device ->
                ZdStat("USB VID:PID", device.id)
                ZdStat("Descriptor classification", device.kind.label)
                ZdStat("Interfaces", device.interfaces.toString())
                ZdStat("Smart-card class interfaces", device.inventory.smartCardInterfaces.toString())
                ZdStat("Vendor-specific interfaces", device.inventory.vendorInterfaces.toString())
                ZdStat("Advertised endpoints", device.inventory.totalEndpoints.toString())
                ZdStat("Driver status", "Not validated")
                ZdStat("USB access permission", if (device.permission) "Granted" else "Not granted")
            }
        }
        Text("USB discovery is not a driver or a card-reading test. A smart-card interface may be contact-only. Descriptor counts are not proof of a usable driver or contactless support. No permissions are requested and no card commands are sent. Refresh after connecting or disconnecting a device.", style = ZdType.Caption, color = ZdColors.Text2)
    }
}
