package com.abhishek.zerodroid.features.ai.domain

import org.junit.Assert.*
import org.junit.Test

class OfflineModelFileTest {
    @Test fun sha256AndBoundedRead() {
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            OfflineModelFile.digest("abc".byteInputStream()))
        assertTrue(runCatching { OfflineModelFile.digest("abc".byteInputStream(), 2) }.isFailure)
        assertTrue(runCatching { OfflineModelFile.digest(byteArrayOf().inputStream()) }.isFailure)
    }
    @Test fun sourceIsPinnedAndDigestHasCorrectShape() {
        assertTrue(OfflineModelFile.SOURCE.contains("e6687177e00897731e7716267eebd4eba0dde7c2"))
        assertTrue(OfflineModelFile.SHA256.matches(Regex("[0-9a-f]{64}")))
    }
}
