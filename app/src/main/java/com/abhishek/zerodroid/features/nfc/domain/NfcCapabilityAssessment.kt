package com.abhishek.zerodroid.features.nfc.domain

/** Presentation-only assessment of Android discovery labels. No commands or credential data. */
internal object NfcCapabilityAssessment {
    data class Summary(val families: List<String>, val ndef: String, val transport: String, val other: Int)

    fun assess(techList: List<String>): Summary {
        val labels = techList.map { it.substringAfterLast('.') }.toSet()
        val families = listOf("NfcA" to "NFC-A", "NfcB" to "NFC-B",
            "NfcF" to "NFC-F", "NfcV" to "NFC-V").filter { it.first in labels }.map { it.second }
        val known = setOf("NfcA", "NfcB", "NfcF", "NfcV", "IsoDep", "Ndef", "NdefFormatable",
            "MifareClassic", "MifareUltralight", "NfcBarcode")
        return Summary(
            families = families,
            ndef = when {
                "Ndef" in labels -> "NDEF technology reported"
                "NdefFormatable" in labels -> "Potentially formattable (not verified)"
                else -> "NDEF not reported"
            },
            transport = if ("IsoDep" in labels) "ISO-DEP reported" else "ISO-DEP not reported",
            other = labels.count { it !in known }
        )
    }
}
