package com.abhishek.zerodroid.features.zhilly.ui

import android.content.Context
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
    val interfaces: Int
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
            interfaces = device.interfaceCount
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
            ZdButton("Inspect connected USB devices", onClick = {
                val result = runCatching { candidates(context) }
                devices = result.getOrDefault(emptyList())
                error = result.isFailure
                inspected = true
            })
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
                Text(
                    if (device.espVendor) "Espressif vendor ID detected; board and firmware not verified."
                    else "Other USB vendor; may be a serial bridge or unrelated peripheral.",
                    color = ZdColors.Text2
                )
                if (device.hid) Text("HID input interface present. Inspect only trusted devices.", color = ZdColors.Text2)
            }
        }
        ZdCard {
            Text("Connection scope", style = ZdType.Heading, color = ZdColors.Text)
            Text("Descriptor inspection only. No USB interfaces are opened, no firmware is written, and no commands are sent.", color = ZdColors.Text2)
            Text("Battery, voice and other telemetry require a verified firmware interface; not connected yet.", color = ZdColors.Text2)
        }
    }
}
