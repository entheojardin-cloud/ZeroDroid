package com.abhishek.zerodroid.features.nfc.domain

/** Standard ISO 15693 system-information response, not NDEF capacity. */
data class NfcVSystemInfo(
    val dsfid: Int? = null,
    val afi: Int? = null,
    val blockCount: Int? = null,
    val blockSize: Int? = null,
    val icReference: Int? = null
) {
    val memoryBytes: Int? get() = blockCount?.let { count -> blockSize?.let { count * it } }
}

internal object NfcVSystemInfoDecoder {
    private fun u(b: Byte): Int = b.toInt() and 0xff

    /** Reject truncated, error, mismatched-tag, and extended-layout responses. */
    fun parse(response: ByteArray, expectedUid: ByteArray): NfcVSystemInfo? {
        if (response.size < 10 || expectedUid.size != 8 || u(response[0]) and 1 != 0) return null
        val flags = u(response[1])
        if (flags and 0xf0 != 0) return null
        if (!response.copyOfRange(2, 10).contentEquals(expectedUid)) return null
        var index = 10
        fun next(): Int? = response.getOrNull(index++)?.let(::u)
        val dsfid = if (flags and 1 != 0) next() ?: return null else null
        val afi = if (flags and 2 != 0) next() ?: return null else null
        var blocks: Int? = null
        var bytes: Int? = null
        if (flags and 4 != 0) {
            blocks = (next() ?: return null) + 1
            val size = next() ?: return null
            if (size and 0xe0 != 0) return null
            bytes = (size and 0x1f) + 1
        }
        val ic = if (flags and 8 != 0) next() ?: return null else null
        if (index != response.size) return null
        return NfcVSystemInfo(dsfid, afi, blocks, bytes, ic)
    }
}
