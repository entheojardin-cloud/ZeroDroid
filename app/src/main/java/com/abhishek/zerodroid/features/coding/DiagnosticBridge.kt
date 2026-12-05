package com.abhishek.zerodroid.features.coding

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal enum class DiagnosticSource(val label: String, val fields: Set<String>) {
    WIFI("Wi-Fi", setOf("network_count", "weak_security_count")),
    BLE("Bluetooth LE", setOf("device_count", "bluetooth_enabled")),
    NFC("NFC", setOf("controller_available", "controller_enabled", "tag_present")),
    SENSORS("Sensors", setOf("pressure_hpa", "vibration_peak_ms2", "magnetic_deviation_ut"))
}

internal data class DiagnosticSnapshot(
    val source: DiagnosticSource,
    val values: Map<String, Double>,
    val capturedAt: Long
) {
    fun preview(now: Long): String =
        source.label + " (displayed result, age " + ((now - capturedAt).coerceAtLeast(0) / 1000) +
            "s; may include demo data): " + values.entries.joinToString(", ") { (key, value) -> "$key=$value" }
}

/** Explicitly shared, numeric-only snapshots. No raw identifiers or device operations. */
internal object DiagnosticBridge {
    private val mutable = MutableStateFlow<List<DiagnosticSnapshot>>(emptyList())
    val snapshots = mutable.asStateFlow()
    private const val MAX_AGE_MS = 15 * 60 * 1000L

    @Synchronized
    fun publish(source: DiagnosticSource, values: Map<String, Double>, now: Long = android.os.SystemClock.elapsedRealtime()) {
        require(values.isNotEmpty() && values.keys.all { it in source.fields })
        require(values.values.all { it.isFinite() })
        val snapshot = DiagnosticSnapshot(source, values.toMap(), now)
        mutable.value = (mutable.value.filter { it.source != source } + snapshot)
    }

    @Synchronized
    fun clear() { mutable.value = emptyList() }

    fun fresh(items: List<DiagnosticSnapshot>, now: Long): List<DiagnosticSnapshot> =
        items.filter { now >= it.capturedAt && now - it.capturedAt <= MAX_AGE_MS }

    fun preview(items: List<DiagnosticSnapshot>, now: Long): String =
        fresh(items, now).joinToString("\n") { it.preview(now) }
}
