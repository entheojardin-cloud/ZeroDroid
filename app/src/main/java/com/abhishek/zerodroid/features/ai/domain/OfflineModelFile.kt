package com.abhishek.zerodroid.features.ai.domain

import java.io.File
import java.io.InputStream
import java.io.IOException
import java.security.MessageDigest

/** An explicitly pinned model, not arbitrary downloaded native model input. */
internal object OfflineModelFile {
    const val NAME = "Qwen3-0.6B.litertlm"
    const val SHA256 = "c5f39b4191926786c3e6668b62af4d6eb15248dfc7a5348252a9b406f33f2108"
    const val MAX_BYTES = 700L * 1024 * 1024
    const val SOURCE = "https://huggingface.co/litert-community/Qwen3-0.6B/blob/e6687177e00897731e7716267eebd4eba0dde7c2/Qwen3-0.6B.litertlm"

    fun digest(input: InputStream, maxBytes: Long = MAX_BYTES, consume: (ByteArray, Int) -> Unit = { _, _ -> }): String {
        val md = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(128 * 1024)
        var total = 0L
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            if (n == 0) continue
            total += n
            if (total > maxBytes) throw IOException("Model exceeds the allowed size")
            md.update(buffer, 0, n)
            consume(buffer, n)
        }
        if (total == 0L) throw IOException("Empty model file")
        return md.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
    }

    fun verified(file: File): Boolean = file.isFile && file.length() in 1..MAX_BYTES &&
        file.inputStream().use { digest(it) == SHA256 }

    fun importModel(input: InputStream, destination: File) {
        require(destination.parentFile?.isDirectory == true)
        val temp = File(destination.parentFile, ".offline-model-import")
        try {
            if (destination.parentFile!!.usableSpace < MAX_BYTES + 64L * 1024 * 1024)
                throw IOException("Not enough free storage for model import")
            val hash = temp.outputStream().use { output ->
                digest(input) { bytes, count -> output.write(bytes, 0, count) }
            }
            if (hash != SHA256) throw IOException("Model checksum does not match the pinned release")
            if (!temp.renameTo(destination)) throw IOException("Could not save verified model")
        } finally {
            temp.delete()
        }
    }
}
