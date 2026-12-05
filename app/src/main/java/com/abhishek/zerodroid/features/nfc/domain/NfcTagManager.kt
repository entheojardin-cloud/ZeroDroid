package com.abhishek.zerodroid.features.nfc.domain

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.IsoDep
import android.nfc.tech.MifareClassic
import android.nfc.tech.MifareUltralight
import android.nfc.tech.Ndef
import android.nfc.tech.NfcA
import android.nfc.tech.NfcB
import android.nfc.tech.NfcF
import android.nfc.tech.NfcBarcode
import android.nfc.tech.NfcV
import android.util.Log

class NfcTagManager {

    companion object {
        private const val TAG = "NfcTagManager"
    }

    fun parseTag(tag: Tag): NfcTagInfo {
        val uid = tag.id.joinToString(":") { "%02X".format(it) }
        val techList = tag.techList.map { it.substringAfterLast('.') }
        val tagType = detectTagType(tag)

        var atqa: String? = null
        var sak: String? = null
        try {
            val nfcA = NfcA.get(tag)
            if (nfcA != null) {
                atqa = nfcA.atqa.joinToString(" ") { "%02X".format(it) }
                sak = "%02X".format(nfcA.sak.toInt())
            }
        } catch (e: Exception) {
            Log.d(TAG, "Tag does not support NFC-A (no ATQA/SAK)", e)
        }

        var inspection = if ("NfcV" in techList) NfcInspectionDecoder.iso15693(tag.id) else NfcInspection()
        inspection = inspection.copy(protocol = discoverProtocol(tag))
        NfcV.get(tag)?.let { v ->
            inspection = inspection.copy(dsfid = NfcInspectionDecoder.hex(v.dsfId), responseFlags = NfcInspectionDecoder.hex(v.responseFlags))
        }
        val ndefMessages = try {
            val ndef = Ndef.get(tag)
            if (ndef == null) emptyList() else {
                try {
                    ndef.connect()
                    inspection = inspection.copy(ndefCapacity = ndef.maxSize, ndefWritable = ndef.isWritable)
                    val msg = ndef.ndefMessage
                    if (msg == null) emptyList() else {
                        val bytes = msg.toByteArray()
                        inspection = inspection.copy(ndefByteCount = bytes.size, ndefPreviewHex = NfcInspectionDecoder.previewHex(bytes), ndefPreviewAscii = NfcInspectionDecoder.previewAscii(bytes))
                        NdefParser.parse(msg)
                    }
                } finally {
                    runCatching { ndef.close() }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to read NDEF messages from tag", e)
            emptyList()
        }

        NfcV.get(tag)?.let { v ->
            try {
                val uid = tag.id
                if (uid.size == 8 && (uid.last().toInt() and 0xff) == 0xe0) {
                    v.connect()
                    val response = v.transceive(byteArrayOf(0x22, 0x2b) + uid)
                    val result = NfcVSystemInfoDecoder.parse(response, uid)
                    inspection = inspection.copy(systemInfo = result, systemInfoStatus = if (result != null) "Reported by tag" else "Unsupported or unrecognized response")
                    val count = result?.blockCount
                    if (count != null && count in 1..256) {
                        val statuses = MutableList<Boolean?>(count) { null }
                        // Bounded standard status queries; never read block payloads or change protection.
                        for (start in 0 until count step 16) {
                            val length = minOf(16, count - start)
                            val chunk = runCatching {
                                NfcVChipProfile.parseLockStatus(v.transceive(byteArrayOf(0x22, 0x2c) + uid + byteArrayOf(start.toByte(), (length - 1).toByte())), length)
                            }.getOrNull() ?: break
                            chunk.forEachIndexed { offset, status -> statuses[start + offset] = status }
                        }
                        if (NfcVChipProfile.isLikelySlix2(inspection)) statuses[79] = null
                        inspection = inspection.copy(blockLocks = statuses, blockLockStatus = if (statuses.any { it != null }) "Reported lock bits; unknown entries not inferred" else "Unavailable or unsupported")
                    }
                } else {
                    inspection = inspection.copy(systemInfoStatus = "Unsupported UID layout")
                }
            } catch (e: Exception) {
                if (inspection.systemInfo == null) {
                    inspection = inspection.copy(systemInfoStatus = when (e) {
                        is android.nfc.TagLostException -> NfcVScanQuality.LOST
                        is java.io.IOException -> NfcVScanQuality.IO
                        is SecurityException -> NfcVScanQuality.DENIED
                        else -> NfcVScanQuality.OTHER
                    })
                }
            } finally {
                runCatching { v.close() }
            }
        }

        return NfcTagInfo(
            uid = uid,
            techList = techList,
            atqa = atqa,
            sak = sak,
            tagType = tagType,
            ndefMessages = ndefMessages,
            inspection = inspection
        )
    }

    fun writeNdefText(tag: Tag, text: String): WriteResult {
        return try {
            val ndef = Ndef.get(tag) ?: return WriteResult.Error("Tag is not NDEF formatted")
            ndef.connect()
            if (!ndef.isWritable) {
                ndef.close()
                return WriteResult.Error("Tag is read-only")
            }
            val record = NdefRecord.createTextRecord("en", text)
            val message = NdefMessage(arrayOf(record))
            if (message.toByteArray().size > ndef.maxSize) {
                ndef.close()
                return WriteResult.Error("Data too large (${message.toByteArray().size}/${ndef.maxSize} bytes)")
            }
            ndef.writeNdefMessage(message)
            ndef.close()
            WriteResult.Success
        } catch (e: Exception) {
            WriteResult.Error("Write failed: ${e.message}")
        }
    }

    fun writeNdefUri(tag: Tag, uri: String): WriteResult {
        return try {
            val ndef = Ndef.get(tag) ?: return WriteResult.Error("Tag is not NDEF formatted")
            ndef.connect()
            if (!ndef.isWritable) {
                ndef.close()
                return WriteResult.Error("Tag is read-only")
            }
            val record = NdefRecord.createUri(uri)
            val message = NdefMessage(arrayOf(record))
            if (message.toByteArray().size > ndef.maxSize) {
                ndef.close()
                return WriteResult.Error("Data too large")
            }
            ndef.writeNdefMessage(message)
            ndef.close()
            WriteResult.Success
        } catch (e: Exception) {
            WriteResult.Error("Write failed: ${e.message}")
        }
    }

    private fun discoverProtocol(tag: Tag): NfcProtocolDetails {
        var details = NfcProtocolDetails()
        // These getters use discovery metadata. No new APDUs or write commands.
        runCatching {
            NfcB.get(tag)?.let { b ->
                details = details.copy(
                    nfcBApplicationData = NfcProtocolLabels.hex(b.applicationData),
                    nfcBProtocolInfo = NfcProtocolLabels.hex(b.protocolInfo)
                )
            }
        }
        runCatching {
            NfcF.get(tag)?.let { f ->
                details = details.copy(
                    felicaSystemCode = NfcProtocolLabels.hex(f.systemCode),
                    felicaManufacturerBytes = NfcProtocolLabels.hex(f.manufacturer)
                )
            }
        }
        runCatching {
            IsoDep.get(tag)?.let { iso ->
                details = details.copy(
                    isoDepHistoricalBytes = NfcProtocolLabels.hex(iso.historicalBytes),
                    isoDepHigherLayerResponse = NfcProtocolLabels.hex(iso.hiLayerResponse),
                    isoDepMaxTransceiveBytes = runCatching { iso.maxTransceiveLength }.getOrNull(),
                    isoDepExtendedApdu = runCatching { iso.isExtendedLengthApduSupported }.getOrNull()
                )
            }
        }
        runCatching {
            NfcBarcode.get(tag)?.let { barcode ->
                details = details.copy(barcodeType = if (barcode.type == NfcBarcode.TYPE_KOVIO) "Kovio / Thinfilm" else "Unknown barcode type")
            }
        }
        return details
    }

    private fun detectTagType(tag: Tag): String {
        val techList = tag.techList.toList()
        return when {
            techList.any { it.contains("MifareClassic") } -> {
                val mc = MifareClassic.get(tag)
                when (mc?.type) {
                    MifareClassic.TYPE_CLASSIC -> "MIFARE Classic ${mc.size}B"
                    MifareClassic.TYPE_PLUS -> "MIFARE Plus"
                    MifareClassic.TYPE_PRO -> "MIFARE Pro"
                    else -> "MIFARE Classic"
                }
            }
            techList.any { it.contains("MifareUltralight") } -> {
                val mu = MifareUltralight.get(tag)
                when (mu?.type) {
                    MifareUltralight.TYPE_ULTRALIGHT -> "NTAG/Ultralight"
                    MifareUltralight.TYPE_ULTRALIGHT_C -> "Ultralight C"
                    else -> "NTAG/Ultralight"
                }
            }
            techList.any { it.contains("IsoDep") } -> "ISO 14443-4 (ISO-DEP)"
            techList.any { it.contains("NfcA") } -> "NFC-A (ISO 14443-3A)"
            techList.any { it.contains("NfcB") } -> "NFC-B (ISO 14443-3B)"
            techList.any { it.contains("NfcF") } -> "NFC-F (FeliCa)"
            techList.any { it.contains("NfcV") } -> "NFC-V (ISO 15693)"
            techList.any { it.endsWith(".NfcBarcode") } -> "NFC Barcode"
            techList.any { it.endsWith(".Ndef") } -> "NDEF-compatible tag"
            else -> "Unknown"
        }
    }
}
