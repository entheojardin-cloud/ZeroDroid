package com.abhishek.zerodroid.features.firmware

import java.io.InputStream
import org.json.JSONArray
import org.json.JSONObject

/** Portable metadata only, not a flash dump or a trusted firmware manifest. */
internal object FirmwareInventoryBackup {
    const val MAX_BYTES = 256 * 1024
    private const val FORMAT = "zerodroid-firmware-inventory"
    private const val VERSION = 1

    fun encode(records: List<FirmwareInspection>): String = JSONObject().apply {
        put("format", FORMAT)
        put("version", VERSION)
        put("records", JSONArray(FirmwareInventory.encode(records)))
    }.toString()

    fun decode(raw: String): List<FirmwareInspection> {
        require(raw.toByteArray(Charsets.UTF_8).size <= MAX_BYTES) { "Backup too large" }
        val root = JSONObject(raw)
        require(root.getString("format") == FORMAT && root.getInt("version") == VERSION) {
            "Unsupported backup format"
        }
        val array = root.getJSONArray("records")
        require(array.length() <= FirmwareInventory.MAX_RECORDS) { "Too many records" }
        val records = FirmwareInventory.decode(array.toString())
        require(records.size == array.length()) { "Invalid or duplicate records" }
        return records
    }

    fun read(stream: InputStream): List<FirmwareInspection> {
        val buffer = ByteArray(MAX_BYTES + 1)
        var used = 0
        while (used < buffer.size) {
            val count = stream.read(buffer, used, buffer.size - used)
            if (count < 0) break
            if (count == 0) {
                val next = stream.read()
                if (next < 0) break
                buffer[used++] = next.toByte()
            } else used += count
        }
        require(used <= MAX_BYTES) { "Backup too large" }
        return decode(String(buffer, 0, used, Charsets.UTF_8))
    }

    /** Keep current records first and fill available slots; never evict on restore. */
    fun merge(current: List<FirmwareInspection>, imported: List<FirmwareInspection>): List<FirmwareInspection> =
        (current + imported).distinctBy { it.name to it.sha256 }.take(FirmwareInventory.MAX_RECORDS)
}
