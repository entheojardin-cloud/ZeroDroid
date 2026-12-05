package com.abhishek.zerodroid.features.nfc.domain

import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.Locale
import java.security.MessageDigest

/** Bounded, read-only, format-neutral file analysis. No tag operations. */
internal object HexExplorer {
    const val MAX_BYTES = 64 * 1024
    const val PAGE_BYTES = 64
    const val ROW_BYTES = 8

    data class Row(val offset: Int, val bytes: List<Int>) {
        val ascii: String get() = bytes.joinToString("") { printable(it) }
    }

    fun read(input: InputStream): ByteArray {
        val result = ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        while (true) {
            val count = input.read(buffer)
            if (count == -1) break
            if (count == 0) {
                val next = input.read()
                if (next == -1) break
                require(result.size() < MAX_BYTES) { "File exceeds 64 KiB" }
                result.write(next)
            } else {
                require(count <= MAX_BYTES - result.size()) { "File exceeds 64 KiB" }
                result.write(buffer, 0, count)
            }
        }
        return result.toByteArray()
    }

    fun pages(data: ByteArray): Int = maxOf(1, (data.size + PAGE_BYTES - 1) / PAGE_BYTES)

    fun rows(data: ByteArray, page: Int): List<Row> {
        require(page in 0 until pages(data))
        val start = page * PAGE_BYTES
        val end = minOf(data.size, start + PAGE_BYTES)
        return (start until end step ROW_BYTES).map { offset ->
            Row(offset, (offset until minOf(end, offset + ROW_BYTES)).map { data[it].toInt() and 255 })
        }
    }

    fun parseOffset(input: String, size: Int): Int? {
        val value = input.trim()
        val isHex = value.startsWith("0x", ignoreCase = true)
        val digits = if (isHex) value.drop(2) else value
        val pattern = if (isHex) Regex("[0-9a-fA-F]+") else Regex("[0-9]+")
        if (!pattern.matches(digits)) return null
        return digits.toIntOrNull(if (isHex) 16 else 10)?.takeIf { it in 0 until size }
    }

    fun sha256(data: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(data).joinToString("") { hex(it.toInt()) }.lowercase(Locale.ROOT)

    fun hex(value: Int): String = String.format(Locale.ROOT, "%02X", value and 255)
    fun offset(value: Int): String = String.format(Locale.ROOT, "%04X", value)
    fun binary(value: Int): String = (value and 255).toString(2).padStart(8, '0')
    fun printable(value: Int): String = if (value in 32..126) value.toChar().toString() else "."
    fun sample(): ByteArray = "ZERODROID LAB\u0000SYNTHETIC DATA\u0000".toByteArray(Charsets.US_ASCII) +
        ByteArray(100) { (it * 17).toByte() }
}
