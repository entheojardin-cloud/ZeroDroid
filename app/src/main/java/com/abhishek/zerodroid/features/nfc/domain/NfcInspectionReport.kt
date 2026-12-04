package com.abhishek.zerodroid.features.nfc.domain

import org.json.JSONObject
import org.json.JSONArray

/** Metadata-only export. Deliberately excludes tag identifiers, payloads and memory contents. */
internal object NfcInspectionReport {
    private fun fields(tag: NfcTagInfo): Map<String, Any?> {
        val i = tag.inspection
        val s = i.systemInfo
        return linkedMapOf(
            "schema_version" to 2,
            "timestamp_ms" to tag.timestamp,
            "tag_type" to tag.tagType,
            "technologies" to tag.techList.joinToString(";"),
            "frequency_mhz" to 13.56,
            "protocol_families" to NfcProtocolLabels.describe(tag.techList).joinToString(";"),
            "iso_dep_phone_transceive_limit_bytes" to i.protocol.isoDepMaxTransceiveBytes,
            "iso_dep_phone_extended_apdu" to i.protocol.isoDepExtendedApdu,
            "nfc_barcode_type" to i.protocol.barcodeType,
            "manufacturer" to i.manufacturer,
            "manufacturer_code" to i.manufacturerCode,
            "likely_chip" to NfcVChipProfile.identify(i),
            "block_lock_status" to i.blockLockStatus,
            "locked_blocks" to i.blockLocks.takeIf { it.isNotEmpty() }?.count { it == true },
            "lock_bit_clear_blocks" to i.blockLocks.takeIf { it.isNotEmpty() }?.count { it == false },
            "unknown_lock_blocks" to i.blockLocks.takeIf { it.isNotEmpty() }?.count { it == null },
            "product_code" to i.productCode,
            "system_info_status" to i.systemInfoStatus,
            "afi" to s?.afi,
            "dsfid" to s?.dsfid,
            "ic_reference" to s?.icReference,
            "block_count" to s?.blockCount,
            "block_size_bytes" to s?.blockSize,
            "reported_memory_bytes" to s?.memoryBytes,
            "ndef_capacity_bytes" to i.ndefCapacity,
            "ndef_writable" to i.ndefWritable,
            "ndef_message_bytes" to i.ndefByteCount
        )
    }

    fun json(tag: NfcTagInfo): String = JSONObject().apply {
        fields(tag).forEach { (key, value) -> put(key, value ?: JSONObject.NULL) }
    }.toString(2)

    fun historyJson(tags: List<NfcTagInfo>): String = JSONObject().apply {
        put("schema_version", 2)
        put("report_count", tags.size)
        put("reports", JSONArray().apply {
            tags.forEach { put(JSONObject(json(it))) }
        })
    }.toString(2)

    fun csv(tag: NfcTagInfo): String = historyCsv(listOf(tag))

    fun historyCsv(tags: List<NfcTagInfo>): String {
        if (tags.isEmpty()) return ""
        val rows = tags.map(::fields)
        val values = rows.first()
        fun cell(value: Any?): String {
            val raw = value?.toString().orEmpty()
            val safe = if (value is String && raw.trimStart().firstOrNull() in listOf('=', '+', '-', '@')) "'" + raw else raw
            return "\"" + safe.replace("\"", "\"\"") + "\""
        }
        return values.keys.joinToString(",") { cell(it) } + "\r\n" +
            rows.joinToString("\r\n", postfix = "\r\n") { row ->
                row.values.joinToString(",") { cell(it) }
            }
    }
}
