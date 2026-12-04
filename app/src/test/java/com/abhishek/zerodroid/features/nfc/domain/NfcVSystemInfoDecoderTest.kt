package com.abhishek.zerodroid.features.nfc.domain

import org.junit.Assert.*
import org.junit.Test

class NfcVSystemInfoDecoderTest {
    private val uid = byteArrayOf(0x66, 0x92.toByte(), 0xd3.toByte(), 0x59, 8, 1, 4, 0xe0.toByte())
    @Test fun readsAllStandardFields() {
        val response = byteArrayOf(0, 15) + uid + byteArrayOf(1, 2, 27, 3, 4)
        val result = requireNotNull(NfcVSystemInfoDecoder.parse(response, uid))
        assertEquals(1, result.dsfid)
        assertEquals(2, result.afi)
        assertEquals(28, result.blockCount)
        assertEquals(4, result.blockSize)
        assertEquals(112, result.memoryBytes)
        assertEquals(4, result.icReference)
    }
    @Test fun handlesMissingOptionalFields() {
        val result = requireNotNull(NfcVSystemInfoDecoder.parse(byteArrayOf(0, 0) + uid, uid))
        assertNull(result.memoryBytes)
        assertNull(result.afi)
    }
    @Test fun rejectsTruncatedAndErrorResponses() {
        assertNull(NfcVSystemInfoDecoder.parse(byteArrayOf(0, 4) + uid + byteArrayOf(27), uid))
        assertNull(NfcVSystemInfoDecoder.parse(byteArrayOf(1, 1), uid))
        assertNull(NfcVSystemInfoDecoder.parse(byteArrayOf(0, 0) + ByteArray(8), uid))
        assertNull(NfcVSystemInfoDecoder.parse(byteArrayOf(0, 16) + uid, uid))
    }
}
