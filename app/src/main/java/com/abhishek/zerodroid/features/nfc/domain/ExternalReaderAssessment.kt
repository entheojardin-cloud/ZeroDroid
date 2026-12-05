package com.abhishek.zerodroid.features.nfc.domain

/** USB descriptor classification only. CCID does not establish contactless capability. */
internal object ExternalReaderAssessment {
    enum class Kind(val label: String) {
        SMART_CARD("Smart-card / CCID interface (NFC unverified)"),
        VENDOR_SPECIFIC("Vendor-specific interface (reader status unknown)"),
        OTHER("Other USB device (reader status unknown)")
    }

    fun classify(deviceClass: Int, interfaceClasses: List<Int>): Kind {
        val classes = interfaceClasses + deviceClass
        return when {
            0x0B in classes -> Kind.SMART_CARD
            0xFF in classes -> Kind.VENDOR_SPECIFIC
            else -> Kind.OTHER
        }
    }

    /** Standard USB descriptor metadata; does not imply a usable reader driver. */
    data class InterfaceShape(val interfaceClass: Int, val endpointCount: Int)
    data class Inventory(val smartCardInterfaces: Int, val vendorInterfaces: Int, val totalEndpoints: Int)

    fun inventory(interfaces: List<InterfaceShape>): Inventory = Inventory(
        smartCardInterfaces = interfaces.count { it.interfaceClass == 0x0B },
        vendorInterfaces = interfaces.count { it.interfaceClass == 0xFF },
        totalEndpoints = interfaces.sumOf { it.endpointCount.coerceAtLeast(0) }
    )

    fun hexId(value: Int): String = value.toString(16).uppercase(java.util.Locale.ROOT).padStart(4, '0')
}
