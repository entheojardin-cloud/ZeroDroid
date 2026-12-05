package com.abhishek.zerodroid.features.firmware

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FirmwareInventoryBackupTest {
    private fun entry(name: String) = FirmwareInspection(name, 1L, "a".repeat(64), 233)

    @Test
    fun portableBackupRoundTrip() {
        val records = listOf(entry("first"), entry("second"))
        val encoded = FirmwareInventoryBackup.encode(records)
        assertEquals(records, FirmwareInventoryBackup.read(encoded.byteInputStream()))
    }

    @Test
    fun rejectsMalformedAndOversizedBackups() {
        assertTrue(runCatching { FirmwareInventoryBackup.decode("{}") }.isFailure)
        assertTrue(runCatching {
            FirmwareInventoryBackup.read(ByteArray(FirmwareInventoryBackup.MAX_BYTES + 1).inputStream())
        }.isFailure)
    }

    @Test
    fun mergePreservesExistingRecordsAndCapacity() {
        val current = (1..29).map { entry("record $it") }
        val imported = listOf(current.first(), entry("new"), entry("overflow"))
        val merged = FirmwareInventoryBackup.merge(current, imported)
        assertEquals(30, merged.size)
        assertEquals(current, merged.take(29))
        assertEquals(entry("new"), merged.last())
    }

    @Test
    fun emptyBackupRoundTrip() {
        assertTrue(FirmwareInventoryBackup.decode(FirmwareInventoryBackup.encode(emptyList())).isEmpty())
    }
}
