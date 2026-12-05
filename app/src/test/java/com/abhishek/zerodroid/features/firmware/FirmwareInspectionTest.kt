package com.abhishek.zerodroid.features.firmware

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FirmwareInspectionTest {
    @Test
    fun knownDigestAndReferenceComparison() = runBlocking {
        val result = "abc".byteInputStream().use { inspectFirmware("sample", it) }
        val expected = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        assertEquals(3L, result.bytes)
        assertEquals(expected, result.sha256)
        assertTrue(result.compareHash(expected.uppercase()).startsWith("Hash matches"))
        assertTrue(result.compareHash("0".repeat(64)).startsWith("Hash mismatch"))
        assertTrue(result.compareHash("xyz").startsWith("Enter"))
    }

    @Test
    fun emptyAndMagicAreDistinct() = runBlocking {
        val empty = byteArrayOf().inputStream().use { inspectFirmware("empty", it) }
        val image = byteArrayOf(0xE9.toByte()).inputStream().use { inspectFirmware("demo", it) }
        assertEquals("Empty file", empty.formatHint)
        assertTrue(image.formatHint.contains("not proof of compatibility"))
    }

    @Test
    fun rejectsFilesOverLimit() = runBlocking {
        val result = runCatching {
            byteArrayOf(1, 2, 3).inputStream().use { inspectFirmware("large", it, limit = 2) }
        }
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }
}
