package com.abhishek.zerodroid.features.nfc.domain

import org.junit.Assert.*
import org.junit.Test

class NfcVChipProfileTest {
    private val tag = NfcInspection(
        normalizedUid = "E0:04:01:08:00:00:00:00",
        manufacturerCode = "04",
        productCode = "01",
        systemInfo = NfcVSystemInfo(blockCount = 80, blockSize = 4)
    )
    @Test fun identifiesSlix2WithMatchingGeometry() {
        assertTrue(NfcVChipProfile.isLikelySlix2(tag))
        assertFalse(NfcVChipProfile.isLikelySlix2(tag.copy(systemInfo = null)))
        assertFalse(NfcVChipProfile.isLikelySlix2(tag.copy(normalizedUid = "E0:04:01:10:00:00:00:00")))
    }
    @Test fun lockStatusDoesNotGuessUnknownBits() {
        assertEquals(listOf(false, true, null), NfcVChipProfile.parseLockStatus(byteArrayOf(0, 0, 1, 2), 3))
    }
    @Test fun rejectsErrorsAndIncompleteReplies() {
        assertNull(NfcVChipProfile.parseLockStatus(byteArrayOf(1, 1), 1))
        assertNull(NfcVChipProfile.parseLockStatus(byteArrayOf(0, 0), 2))
    }
}
