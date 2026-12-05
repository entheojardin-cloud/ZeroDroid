package com.abhishek.zerodroid.features.nfc.domain

import java.util.Locale
import kotlin.math.log2

/** Offline, format-neutral inspection of user-selected files. */
internal object BinaryAnalysis {
    const val MAX_PATTERN = 128
    const val MAX_RESULTS = 100
    data class Matches(val count: Int, val offsets: List<Int>)
    data class Difference(val offset: Int, val left: Int?, val right: Int?)
    data class Comparison(val count: Int, val differences: List<Difference>)

    fun pattern(text: String, hex: Boolean): ByteArray? {
        if (text.length > 512) return null
        if (!hex) {
            if (text.isEmpty() || text.length > MAX_PATTERN || text.any { it.code > 127 }) return null
            return text.toByteArray(Charsets.US_ASCII)
        }
        val clean = text.filterNot { it.isWhitespace() }
        if (clean.isEmpty() || clean.length % 2 != 0 || clean.length > MAX_PATTERN * 2 ||
            clean.any { it !in '0'..'9' && it !in 'A'..'F' && it !in 'a'..'f' }) return null
        return ByteArray(clean.length / 2) { clean.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    }

    fun search(data: ByteArray, pattern: ByteArray): Matches {
        require(pattern.size in 1..MAX_PATTERN)
        val offsets = mutableListOf<Int>()
        var count = 0
        for (i in 0..(data.size - pattern.size)) {
            if (pattern.indices.all { data[i + it] == pattern[it] }) {
                count++
                if (offsets.size < MAX_RESULTS) offsets.add(i)
            }
        }
        return Matches(count, offsets)
    }

    fun frequencies(data: ByteArray): IntArray = IntArray(256).also { counts ->
        data.forEach { counts[it.toInt() and 255]++ }
    }

    fun entropy(data: ByteArray): Double {
        if (data.isEmpty()) return 0.0
        return frequencies(data).filter { it > 0 }.sumOf {
            val p = it.toDouble() / data.size
            -p * log2(p)
        }
    }

    fun unsigned(data: ByteArray, offset: Int, width: Int, littleEndian: Boolean): Long? {
        require(width == 1 || width == 2 || width == 4)
        if (offset < 0 || offset > data.size - width) return null
        var value = 0L
        for (i in 0 until width) {
            val index = offset + if (littleEndian) width - 1 - i else i
            value = (value shl 8) or (data[index].toLong() and 255L)
        }
        return value
    }

    fun compare(left: ByteArray, right: ByteArray): Comparison {
        val differences = mutableListOf<Difference>()
        var count = 0
        for (i in 0 until maxOf(left.size, right.size)) {
            val a = left.getOrNull(i)?.toInt()?.and(255)
            val b = right.getOrNull(i)?.toInt()?.and(255)
            if (a != b) {
                count++
                if (differences.size < MAX_RESULTS) differences.add(Difference(i, a, b))
            }
        }
        return Comparison(count, differences)
    }

    fun entropyLabel(data: ByteArray): String = String.format(Locale.ROOT, "%.3f", entropy(data))

    fun report(data: ByteArray, other: ByteArray?): String = buildString {
        appendLine("ZeroDroid offline binary analysis")
        appendLine("Primary bytes: ${data.size}")
        appendLine("Primary SHA-256: ${HexExplorer.sha256(data)}")
        appendLine("Entropy (bits/byte): ${entropyLabel(data)}")
        appendLine("Byte counts (hex: count):")
        frequencies(data).forEachIndexed { i, n -> if (n > 0) appendLine("${HexExplorer.hex(i)}: $n") }
        if (other != null) {
            appendLine("Comparison bytes: ${other.size}")
            appendLine("Comparison SHA-256: ${HexExplorer.sha256(other)}")
            appendLine("Differing offsets: ${compare(data, other).count}")
        }
        appendLine("Entropy is descriptive; it does not establish encryption or file type.")
    }

    fun sampleVariant(): ByteArray = HexExplorer.sample().also { it[0] = 'X'.code.toByte() }
}
