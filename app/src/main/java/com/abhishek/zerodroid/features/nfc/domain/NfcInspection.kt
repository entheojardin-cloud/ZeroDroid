package com.abhishek.zerodroid.features.nfc.domain

/** Metadata only: a UID is not proof of authenticity or an exact chip model. */
data class NfcInspection(
    val normalizedUid: String? = null,
    val manufacturer: String? = null,
    val manufacturerCode: String? = null,
    val productCode: String? = null,
    val dsfid: String? = null,
    val responseFlags: String? = null,
    val ndefCapacity: Int? = null,
    val ndefWritable: Boolean? = null,
    val ndefByteCount: Int? = null,
    val ndefPreviewHex: String? = null,
    val ndefPreviewAscii: String? = null,
    val systemInfo: NfcVSystemInfo? = null,
    val systemInfoStatus: String? = null,
    val blockLocks: List<Boolean?> = emptyList(),
    val blockLockStatus: String? = null,
    val protocol: NfcProtocolDetails = NfcProtocolDetails()
)

internal object NfcInspectionDecoder {
    fun hex(value: Byte): String = "%02X".format(value.toInt() and 0xff)

    fun iso15693(uid: ByteArray): NfcInspection {
        if (uid.size != 8) return NfcInspection()
        val normal = when {
            (uid.last().toInt() and 0xff) == 0xe0 -> uid.reversedArray()
            (uid.first().toInt() and 0xff) == 0xe0 -> uid
            else -> return NfcInspection()
        }
        val code = normal[1].toInt() and 0xff
        return NfcInspection(
            normalizedUid = normal.joinToString(":") { hex(it) },
            manufacturer = when (code) {
                0x02 -> "STMicroelectronics"
                0x04 -> "NXP Semiconductors"
                else -> null
            },
            manufacturerCode = hex(normal[1]),
            productCode = hex(normal[2])
        )
    }

    fun previewHex(bytes: ByteArray): String =
        bytes.take(128).joinToString(" ") { hex(it) }

    fun previewAscii(bytes: ByteArray): String =
        bytes.take(128).joinToString("") {
            val value = it.toInt() and 0xff
            if (value in 32..126) value.toChar().toString() else "."
        }
}
