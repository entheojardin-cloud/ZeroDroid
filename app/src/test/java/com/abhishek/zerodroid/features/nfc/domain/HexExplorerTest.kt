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

    @Test fun offsetNavigationAcceptsDecimalAndPrefixedHex() {
        assertEquals(64, HexExplorer.parseOffset("64", 100))
        assertEquals(64, HexExplorer.parseOffset(" 0x40 ", 100))
        assertEquals(99, HexExplorer.parseOffset("0X63", 100))
        assertEquals(65535, HexExplorer.parseOffset("0xFFFF", HexExplorer.MAX_BYTES))
        assertEquals(0, HexExplorer.parseOffset("0", 1))
        listOf("", "-1", "+1", "0x", "FF", "0xGG", "100", "9999999999999999999").forEach {
            assertNull(HexExplorer.parseOffset(it, 100))
        }
        assertNull(HexExplorer.parseOffset("0", 0))
    }

    @Test fun sha256MatchesKnownVectors() {
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", HexExplorer.sha256(byteArrayOf()))
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", HexExplorer.sha256("abc".toByteArray(Charsets.US_ASCII)))
    }

    @Test fun sampleIsExplicitlySynthetic() {
        assertTrue(String(HexExplorer.sample(), Charsets.US_ASCII).contains("SYNTHETIC DATA"))
        assertEquals(2, HexExplorer.pages(HexExplorer.sample()).coerceAtMost(2))
    }
}
