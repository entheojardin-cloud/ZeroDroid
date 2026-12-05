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

    fun hexId(value: Int): String = value.toString(16).uppercase(java.util.Locale.ROOT).padStart(4, '0')
}
