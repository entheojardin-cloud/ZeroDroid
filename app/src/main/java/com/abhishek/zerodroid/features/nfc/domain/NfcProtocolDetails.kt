package com.abhishek.zerodroid.features.nfc.domain

/** Android discovery metadata; not an authenticated chip identity or a memory dump. */
data class NfcProtocolDetails(
    val nfcBApplicationData: String? = null,
    val nfcBProtocolInfo: String? = null,
    val felicaSystemCode: String? = null,
    val felicaManufacturerBytes: String? = null,
    val isoDepHistoricalBytes: String? = null,
    val isoDepHigherLayerResponse: String? = null,
    val isoDepMaxTransceiveBytes: Int? = null,
    val isoDepExtendedApdu: Boolean? = null,
    val barcodeType: String? = null
)

internal object NfcProtocolLabels {
    private val labels = linkedMapOf(
        "NfcA" to "NFC-A / ISO 14443-A",
        "NfcB" to "NFC-B / ISO 14443-B",
        "NfcF" to "NFC-F / FeliCa",
        "NfcV" to "NFC-V / ISO 15693",
        "IsoDep" to "ISO-DEP / ISO 14443-4",
        "MifareClassic" to "MIFARE Classic family",
        "MifareUltralight" to "Ultralight / compatible Type 2",
        "NfcBarcode" to "NFC Barcode",
        "Ndef" to "NDEF",
        "NdefFormatable" to "NDEF formattable"
    )

    fun describe(technologies: List<String>): List<String> {
        val names = technologies.map { it.substringAfterLast('.') }.toSet()
        return labels.filterKeys { it in names }.values.toList()
    }

    fun hex(bytes: ByteArray?): String? =
        bytes?.takeIf { it.isNotEmpty() }?.joinToString(" ") { NfcInspectionDecoder.hex(it) }
}
