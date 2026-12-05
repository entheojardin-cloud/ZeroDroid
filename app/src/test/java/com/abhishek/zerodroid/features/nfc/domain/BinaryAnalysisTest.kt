package com.abhishek.zerodroid.features.nfc.domain

import org.junit.Assert.*
import org.junit.Test

class BinaryAnalysisTest {
    @Test fun patternsAndOverlaps() {
        assertArrayEquals(byteArrayOf(65, 66), BinaryAnalysis.pattern("41 42", true))
        assertArrayEquals(byteArrayOf(65, 66), BinaryAnalysis.pattern("AB", false))
        assertNull(BinaryAnalysis.pattern("4", true))
        assertNull(BinaryAnalysis.pattern("GG", true))
        assertNull(BinaryAnalysis.pattern("é", false))
        assertNull(BinaryAnalysis.pattern("A".repeat(129), false))
        val result = BinaryAnalysis.search(byteArrayOf(1,1,1), byteArrayOf(1,1))
        assertEquals(listOf(0,1), result.offsets)
        assertEquals(2, result.count)
        assertEquals(0, BinaryAnalysis.search(byteArrayOf(1), byteArrayOf(1,1)).count)
        val many = BinaryAnalysis.search(ByteArray(150), byteArrayOf(0))
        assertEquals(150, many.count)
        assertEquals(100, many.offsets.size)
    }

    @Test fun entropyAndCounts() {
        assertEquals(0.0, BinaryAnalysis.entropy(byteArrayOf()), 0.00001)
        assertEquals(0.0, BinaryAnalysis.entropy(ByteArray(20)), 0.00001)
        assertEquals(8.0, BinaryAnalysis.entropy(ByteArray(256) { it.toByte() }), 0.00001)
        assertEquals(2, BinaryAnalysis.frequencies(byteArrayOf(-1,-1))[255])
    }

    @Test fun endianAndBounds() {
        val data = byteArrayOf(1,2,3,4)
        assertEquals(258L, BinaryAnalysis.unsigned(data,0,2,false))
        assertEquals(513L, BinaryAnalysis.unsigned(data,0,2,true))
        assertEquals(4294967295L, BinaryAnalysis.unsigned(ByteArray(4) { -1 },0,4,false))
        assertNull(BinaryAnalysis.unsigned(data,1,4,false))
        assertNull(BinaryAnalysis.unsigned(data,-1,1,false))
    }

    @Test fun comparisonAndReport() {
        val result = BinaryAnalysis.compare(byteArrayOf(1,2), byteArrayOf(1,3,4))
        assertEquals(2,result.count)
        assertEquals(BinaryAnalysis.Difference(2,null,4),result.differences.last())
        assertEquals(1,BinaryAnalysis.compare(HexExplorer.sample(),BinaryAnalysis.sampleVariant()).count)
        assertEquals(100,BinaryAnalysis.compare(ByteArray(150),byteArrayOf()).differences.size)
        val report = BinaryAnalysis.report(byteArrayOf(1),byteArrayOf(2))
        assertTrue(report.contains("Differing offsets: 1"))
        assertTrue(report.contains(HexExplorer.sha256(byteArrayOf(1))))
    }
}
