package com.abhishek.zerodroid.features.nfc.domain

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import java.net.URI

/** Ordinary NDEF text and HTTP(S) records only. No raw block or protection commands. */
internal object NdefEditor {
    data class Outcome(val result: WriteResult, val previous: NdefMessage? = null)

    fun message(value: String, url: Boolean): NdefMessage {
        require(value.isNotBlank() && value.toByteArray(Charsets.UTF_8).size <= 16384) { "Enter a non-empty record of at most 16 KiB." }
        if (url) {
            val parsed = URI(value)
            require(parsed.scheme?.lowercase() in listOf("http", "https") && !parsed.host.isNullOrBlank() && parsed.userInfo == null) { "Enter a valid HTTP or HTTPS URL without embedded credentials." }
        }
        return NdefMessage(if (url) NdefRecord.createUri(value) else NdefRecord.createTextRecord("en", value))
    }

    private fun ordinary(message: NdefMessage): Boolean = message.records.all { record ->
        record.tnf == NdefRecord.TNF_WELL_KNOWN &&
            (record.type.contentEquals(NdefRecord.RTD_TEXT) ||
                (record.type.contentEquals(NdefRecord.RTD_URI) &&
                    record.toUri()?.scheme?.lowercase() in listOf("http", "https")))
    }

    fun replace(tag: Tag, message: NdefMessage): Outcome {
        val ndef = Ndef.get(tag) ?: return Outcome(WriteResult.Error("Not NDEF formatted. Use a blank, formatted test tag."))
        var previous: NdefMessage? = null
        var attempted = false
        return try {
            if (!ordinary(message)) return Outcome(WriteResult.Error("Only ordinary text and web records are supported."))
            ndef.connect()
            if (!ndef.isWritable) return Outcome(WriteResult.Error("Tag is not writable."))
            if (message.toByteArray().size > ndef.maxSize) return Outcome(WriteResult.Error("Record exceeds tag capacity."))
            previous = ndef.ndefMessage
            if (previous != null && !ordinary(previous)) return Outcome(WriteResult.Error("Existing record type is not supported by this editor. No changes made."))
            attempted = true
            ndef.writeNdefMessage(message)
            val actual = ndef.ndefMessage
            if (actual != null && actual.toByteArray().contentEquals(message.toByteArray())) Outcome(WriteResult.Success, previous)
            else Outcome(WriteResult.Error("Write attempted; read-back differs. Rescan before retrying."), previous)
        } catch (e: Exception) {
            Outcome(WriteResult.Error(if (attempted) "Write attempted; verification unavailable. Rescan the tag." else "Unable to read or prepare this tag. No write attempted."), if (attempted) previous else null)
        } finally {
            runCatching { ndef.close() }
        }
    }
}
