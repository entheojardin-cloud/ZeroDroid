package com.abhishek.zerodroid.features.nfc.data

import android.content.Context
import android.util.AtomicFile
import java.io.File

/** Small bounded records in app-private, non-backed-up storage. No identifiers of individual tags. */
internal class NfcLocalRecordStore(context: Context, name: String) {
    private val file = AtomicFile(File(context.noBackupFilesDir, name))

    fun read(): String? = try {
        file.openRead().use { stream ->
            val bytes = ByteArray(8193)
            var total = 0
            while (total < bytes.size) {
                val count = stream.read(bytes, total, bytes.size - total)
                if (count < 0) break
                total += count
            }
            require(total <= 8192)
            bytes.copyOf(total).toString(Charsets.UTF_8)
        }
    } catch (_: java.io.FileNotFoundException) {
        if (file.baseFile.exists()) throw java.io.IOException("Record unavailable")
        null
    }

    fun save(text: String): Boolean {
        val bytes = text.toByteArray(Charsets.UTF_8)
        if (bytes.size > 8192) return false
        val stream = try { file.startWrite() } catch (_: Exception) { return false }
        return try {
            stream.write(bytes)
            file.finishWrite(stream)
            true
        } catch (_: Exception) {
            file.failWrite(stream)
            false
        }
    }
}
