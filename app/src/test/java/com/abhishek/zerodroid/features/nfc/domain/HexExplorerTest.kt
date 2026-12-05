package com.abhishek.zerodroid.features.nfc.domain

import org.junit.Assert.*
import org.junit.Test

class HexExplorerTest {
    @Test fun unsignedRepresentations() {
        assertEquals("FF", HexExplorer.hex(255))
        assertEquals("10000000", HexExplorer.binary(128))
        assertEquals("A", HexExplorer.printable(65))
        assertEquals(".", HexExplorer.printable(0))
        assertEquals(".", HexExplorer.printable(255))
    }

    @Test fun pagesKeepAbsoluteOffsetsAndPartialRows() {
        val bytes = ByteArray(67) { it.toByte() }
        assertEquals(2, HexExplorer.pages(bytes))
        assertEquals(8, HexExplorer.rows(bytes, 0).size)
        val tail = HexExplorer.rows(bytes, 1).single()
        assertEquals(64, tail.offset)
        assertEquals(listOf(64, 65, 66), tail.bytes)
        assertEquals("@AB", tail.ascii)
        assertTrue(HexExplorer.rows(byteArrayOf(), 0).isEmpty())
    }

    @Test fun exactLimitAcceptedAndOversizeRejected() {
        val bytes = ByteArray(HexExplorer.MAX_BYTES)
        assertArrayEquals(bytes, HexExplorer.read(bytes.inputStream()))
        assertThrows(IllegalArgumentException::class.java) {
            HexExplorer.read(ByteArray(HexExplorer.MAX_BYTES + 1).inputStream())
        }
    }

    @Test fun sampleIsExplicitlySynthetic() {
        assertTrue(String(HexExplorer.sample(), Charsets.US_ASCII).contains("SYNTHETIC DATA"))
        assertEquals(2, HexExplorer.pages(HexExplorer.sample()).coerceAtMost(2))
    }
}
