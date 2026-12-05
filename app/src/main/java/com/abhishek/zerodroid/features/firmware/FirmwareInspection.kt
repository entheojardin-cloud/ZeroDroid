package com.abhishek.zerodroid.features.firmware

import java.io.InputStream
import java.security.MessageDigest
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal data class FirmwareInspection(
    val name: String,
    val bytes: Long,
    val sha256: String,
    val firstByte: Int?
) {
    val formatHint: String
        get() = when {
            bytes == 0L -> "Empty file"
            firstByte == 0xE9 -> "ESP image magic present (not proof of compatibility)"
            else -> "Unknown binary or data image"
        }

    fun compareHash(expected: String): String {
        val normalized = expected.trim()
        if (normalized.isEmpty()) return "No trusted reference supplied"
        if (!normalized.matches(Regex("[0-9a-fA-F]{64}"))) return "Enter a 64-character hexadecimal SHA-256"
        return if (sha256.equals(normalized, ignoreCase = true)) "Hash matches supplied reference"
        else "Hash mismatch — do not trust this file"
    }
}

internal suspend fun inspectFirmware(name: String, stream: InputStream, limit: Long = 64L * 1024 * 1024): FirmwareInspection {
    require(limit > 0)
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(32 * 1024)
    var size = 0L
    var first: Int? = null
    while (true) {
        currentCoroutineContext().ensureActive()
        val count = stream.read(buffer)
        if (count < 0) break
        if (count == 0) continue
        require(count.toLong() <= limit - size) { "File exceeds inspection limit" }
        if (first == null) first = buffer[0].toInt() and 0xff
        digest.update(buffer, 0, count)
        size += count
    }
    return FirmwareInspection(name.take(160), size, digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }, first)
}
