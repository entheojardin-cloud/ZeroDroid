package com.abhishek.zerodroid.features.firmware

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FirmwareInventoryTest {
    private fun record(name: String) = FirmwareInspection(name, 1L, "a".repeat(64), 233)

    @Test
    fun roundTripPreservesMetadata() {
        val entries = listOf(record("example"), FirmwareInspection("empty", 0L, "b".repeat(64), null))
        assertEquals(entries, FirmwareInventory.decode(FirmwareInventory.encode(entries)))
    }

    @Test
    fun malformedDataIsRejected() {
        assertTrue(FirmwareInventory.decode("not JSON").isEmpty())
        assertTrue(FirmwareInventory.decode("""[{"name":"bad","bytes":-1,"sha256":"bad","firstByte":1}]""").isEmpty())
    }

    @Test
    fun inventoryIsBoundedAndDeduplicated() {
        val entries = (1..40).map { record("sample $it") }
        val added = FirmwareInventory.add(entries, entries[10])
        assertEquals(30, added.size)
        assertEquals(entries[10], added.first())
        assertEquals(30, added.distinct().size)
    }
}
