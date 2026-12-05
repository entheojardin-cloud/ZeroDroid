package com.abhishek.zerodroid.features.firmware

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Metadata only: never stores firmware contents, source URIs, or USB identifiers. */
internal object FirmwareInventory {
    const val MAX_RECORDS = 30
    private const val KEY = "records_v1"

    fun load(context: Context): List<FirmwareInspection> =
        decode(context.getSharedPreferences("firmware_inventory", Context.MODE_PRIVATE).getString(KEY, null))

    fun save(context: Context, records: List<FirmwareInspection>) {
        context.getSharedPreferences("firmware_inventory", Context.MODE_PRIVATE)
            .edit().putString(KEY, encode(records)).apply()
    }

    fun encode(records: List<FirmwareInspection>): String = JSONArray().apply {
        records.take(MAX_RECORDS).forEach { record ->
            put(JSONObject().apply {
                put("name", record.name.take(160))
                put("bytes", record.bytes)
                put("sha256", record.sha256)
                put("firstByte", record.firstByte ?: JSONObject.NULL)
            })
        }
    }.toString()

    fun decode(raw: String?): List<FirmwareInspection> {
        if (raw.isNullOrBlank() || raw.length > 64 * 1024) return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until minOf(array.length(), MAX_RECORDS)).mapNotNull { index ->
            runCatching {
                val obj = array.getJSONObject(index)
                val name = obj.getString("name").take(160)
                val bytes = obj.getLong("bytes")
                val hash = obj.getString("sha256").lowercase()
                val first = if (obj.isNull("firstByte")) null else obj.getInt("firstByte")
                require(bytes in 0L..(64L * 1024 * 1024))
                require(hash.matches(Regex("[0-9a-f]{64}")))
                require(if (bytes == 0L) first == null else first != null && first in 0..255)
                FirmwareInspection(name, bytes, hash, first)
            }.getOrNull()
        }.distinctBy { it.sha256 to it.name }
    }

    fun add(records: List<FirmwareInspection>, entry: FirmwareInspection): List<FirmwareInspection> =
        (listOf(entry) + records.filterNot { it.sha256 == entry.sha256 && it.name == entry.name }).take(MAX_RECORDS)
}
