package com.abhishek.zerodroid.features.zhilly.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.Switch
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.abhishek.zerodroid.core.ui.zd.ZdButton
import com.abhishek.zerodroid.core.ui.zd.ZdCard
import com.abhishek.zerodroid.ui.theme.ZdColors
import com.abhishek.zerodroid.ui.theme.ZdType

private data class UsbCandidate(
    val name: String,
    val ids: String,
    val espVendor: Boolean,
    val hid: Boolean,
    val interfaces: Int,
    val vendorName: String,
    val interfaceTypes: String
)

private fun candidates(context: Context): List<UsbCandidate> {
    val manager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
        ?: return emptyList()
    return manager.deviceList.values.map { device ->
        UsbCandidate(
            name = runCatching { device.productName }.getOrNull() ?: "USB device",
            ids = "%04X:%04X".format(device.vendorId, device.productId),
            espVendor = device.vendorId == 0x303A,
            hid = device.deviceClass == UsbConstants.USB_CLASS_HID ||
                (0 until device.interfaceCount).any {
                    device.getInterface(it).interfaceClass == UsbConstants.USB_CLASS_HID
                },
            interfaces = device.interfaceCount,
            vendorName = when (device.vendorId) {
                0x303A -> "Espressif"
                0x10C4 -> "Silicon Labs (possible serial bridge)"
                0x1A86 -> "QinHeng (possible serial bridge)"
                0x0403 -> "FTDI (possible serial bridge)"
                else -> "Other vendor"
            },
            interfaceTypes = (0 until device.interfaceCount).joinToString(", ") { index ->
                val iface = device.getInterface(index)
                when (iface.interfaceClass) {
                    UsbConstants.USB_CLASS_HID -> "HID"
                    UsbConstants.USB_CLASS_COMM -> "Communications"
                    UsbConstants.USB_CLASS_CDC_DATA -> "CDC data"
                    UsbConstants.USB_CLASS_VENDOR_SPEC -> "Vendor-specific"
                    UsbConstants.USB_CLASS_MASS_STORAGE -> "Storage"
                    else -> "Class " + iface.interfaceClass
                }
            }.ifBlank { "None reported" }
        )
    }.sortedBy { it.ids }
}

@Composable
fun ZhillyCompanionScreen() {
    val context = LocalContext.current
    val host = context.packageManager.hasSystemFeature(PackageManager.FEATURE_USB_HOST)
    var devices by remember { mutableStateOf(emptyList<UsbCandidate>()) }
    var inspected by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var live by remember { mutableStateOf(true) }
    fun refresh() {
        val result = runCatching { candidates(context) }
        devices = result.getOrDefault(emptyList())
        error = result.isFailure
        inspected = true
    }
    LaunchedEffect(lifecycle, live, host) {
        if (live && host) lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                refresh()
                delay(2000L)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ZdCard {
            Text("Zhilly / XiaoZhi companion", style = ZdType.Title, color = ZdColors.Text)
            Text("External ESP32-S3 hardware detection. This does not install or identify firmware.", color = ZdColors.Text2)
            Text("USB host: " + if (host) "supported" else "not reported", color = ZdColors.Text2)
            Text("Board: T-Embed CC1101 or CC1101 Plus (Plus compatibility unverified).", color = ZdColors.Text2)
        }
        Text("Connect your own board using a data-capable USB-C cable. Avoid connecting untrusted USB keyboards.", color = ZdColors.Text2)
        if (host) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Live USB detection", color = ZdColors.Text)
                Switch(checked = live, onCheckedChange = { live = it })
            }
            ZdButton("Refresh devices", onClick = { refresh() })
        }
        if (error) {
            Text("USB enumeration failed. Reconnect the cable and retry.", color = ZdColors.Text2)
        } else if (inspected && devices.isEmpty()) {
            Text("No USB devices detected. Check cable and USB host mode.", color = ZdColors.Text2)
        }
        devices.forEach { device ->
            ZdCard {
                Text(device.name, style = ZdType.Heading, color = ZdColors.Text)
                Text("VID:PID: " + device.ids + " · Interfaces: " + device.interfaces, color = ZdColors.Text2)
                Text("Vendor: " + device.vendorName, color = ZdColors.Text2)
                Text("Interface classes: " + device.interfaceTypes, color = ZdColors.Text2)
                Text(
                    if (device.espVendor) "Espressif vendor ID detected; board and firmware not verified."
                    else "Other USB vendor; may be a serial bridge or unrelated peripheral.",
                    color = ZdColors.Text2
                )
                if (device.hid) Text("HID input interface present. Inspect only trusted devices.", color = ZdColors.Text2)
            }
        }
        if (inspected && !error) {
            ZdButton("Share hardware report", onClick = {
                val report = buildString {
                    appendLine("ZeroDroid Zhilly companion — USB descriptor report")
                    appendLine("Firmware and board model not verified.")
                    appendLine("Connected USB devices: " + devices.size)
                    devices.forEach { device ->
                        appendLine(device.ids + " | " + device.vendorName + " | " + device.interfaceTypes + " | HID: " + device.hid)
                    }
                }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, report)
                }
                context.startActivity(Intent.createChooser(intent, "Share USB diagnostics"))
            })
        }
        ZdCard {
            Text("Connection scope", style = ZdType.Heading, color = ZdColors.Text)
            Text("Descriptor inspection only. No USB interfaces are opened, no firmware is written, and no commands are sent.", color = ZdColors.Text2)
            Text("Battery, voice and other telemetry require a verified firmware interface; not connected yet.", color = ZdColors.Text2)
        }
    }
}
