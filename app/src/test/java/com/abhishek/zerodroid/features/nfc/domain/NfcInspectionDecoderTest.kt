package com.abhishek.zerodroid.features.nfc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NfcInspectionDecoderTest {
    @Test fun normalizesAndroidUid() {
        val uid = byteArrayOf(0x66, 0x92.toByte(), 0xd3.toByte(), 0x59, 0x08, 0x01, 0x04, 0xe0.toByte())
        val result = NfcInspectionDecoder.iso15693(uid)
        assertEquals("E0:04:01:08:59:D3:92:66", result.normalizedUid)
        assertEquals("NXP Semiconductors", result.manufacturer)
        assertEquals("01", result.productCode)
    }
    @Test fun rejectsInvalidUid() {
        assertNull(NfcInspectionDecoder.iso15693(byteArrayOf(1, 2)).normalizedUid)
        assertNull(NfcInspectionDecoder.iso15693(ByteArray(8)).manufacturer)
    }
    @Test fun preservesUnknownCode() {
        val result = NfcInspectionDecoder.iso15693(byteArrayOf(0xe0.toByte(), 0x7f, 0x01, 0, 0, 0, 0, 1))
        assertEquals("7F", result.manufacturerCode)
        assertNull(result.manufacturer)
    }
    @Test fun previewsAreBoundedAndPrintable() {
        assertEquals("00 41 FF", NfcInspectionDecoder.previewHex(byteArrayOf(0, 65, -1)))
        assertEquals(".A.", NfcInspectionDecoder.previewAscii(byteArrayOf(0, 65, -1)))
        assertEquals(128, NfcInspectionDecoder.previewAscii(ByteArray(256)).length)
    }
}
