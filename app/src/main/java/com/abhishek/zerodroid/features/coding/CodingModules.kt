package com.abhishek.zerodroid.features.coding

import android.content.Context
import android.hardware.usb.UsbManager
import com.abhishek.zerodroid.core.hardware.HardwareChecker
import com.abhishek.zerodroid.features.firmware.FirmwareInventory
import com.abhishek.zerodroid.navigation.ToolCatalog
import com.abhishek.zerodroid.navigation.HardwareRequirement

internal data class CodingModule(val route: String, val name: String, val purpose: String, val requirement: HardwareRequirement)

internal object CodingModules {
    val all: List<CodingModule> by lazy {
        ToolCatalog.tools.filter { it.route != "local_ai" }.map {
            val purpose = when (it.route) {
                "nfc" -> "Explain tag technologies, data formats and read-only laboratory diagnostics."
                "ir" -> "Explain infrared signal formats and ordinary remote-control diagnostics."
                "wardriving" -> "Explain aggregate Wi-Fi coverage and authorized survey reports."
                "network_scanner" -> "Explain authorized network inventory and defensive diagnostics."
                "ble", "bluetooth_classic" -> "Explain Bluetooth protocols and authorized device diagnostics."
                "gps", "signal_logger", "proximity_radar" -> "Explain measurement quality and aggregate sensor diagnostics."
                else -> it.job
            }
            CodingModule(it.route, it.name, purpose, it.requirement)
        } + listOf(
            CodingModule("firmware_manager", "Firmware Manager", "Inspect local binary metadata, integrity and inventory backups.", HardwareRequirement.NONE),
            CodingModule("zhilly_companion", "Zhilly Companion", "Inspect USB descriptors and external board readiness.", HardwareRequirement.OTG)
        )
    }

    fun find(route: String?): CodingModule? = all.firstOrNull { it.route == route }

    /** Local metadata only. No permission requests, scans, external connections, or device writes. */
    fun snapshot(context: Context, module: CodingModule): String {
        val hardware = when (module.requirement) {
            HardwareRequirement.NONE -> "No specific hardware required."
            HardwareRequirement.MULTI, HardwareRequirement.MIC -> "Hardware readiness not checked."
            else -> runCatching {
                if (module.requirement.isAvailable(HardwareChecker(context))) "Required hardware reported present; runtime access not verified."
                else "Required hardware not reported present."
            }.getOrDefault("Hardware availability unknown.")
        }
        val details = when (module.route) {
            "firmware_manager" -> runCatching {
                "Saved firmware metadata records: " + FirmwareInventory.load(context).size + ". Compatibility unverified."
            }.getOrDefault("Inventory count unavailable.")
            "usb", "zhilly_companion" -> runCatching {
                val manager = context.getSystemService(Context.USB_SERVICE) as? UsbManager
                if (manager == null) "USB count unavailable." else "Connected USB descriptors: " + manager.deviceList.size + ". Identity and firmware unverified."
            }.getOrDefault("USB count unavailable.")
            else -> "No live scan or result feed attached."
        }
        return "Module: " + module.name + "\nPurpose: " + module.purpose +
            "\nHardware: " + hardware + "\nDiagnostics: " + details +
            "\nOnly explain or review authorized diagnostics; do not infer missing results."
    }
}
