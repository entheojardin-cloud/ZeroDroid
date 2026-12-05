package com.abhishek.zerodroid.features.coding

import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class DiagnosticBridgeTest {
    @After fun cleanup() { DiagnosticBridge.clear() }

    @Test fun onlyLatestSnapshotPerSourceIsKept() {
        DiagnosticBridge.publish(DiagnosticSource.WIFI, mapOf("network_count" to 2.0), 100)
        DiagnosticBridge.publish(DiagnosticSource.WIFI, mapOf("network_count" to 5.0), 200)
        DiagnosticBridge.publish(DiagnosticSource.BLE, mapOf("device_count" to 3.0), 300)
        assertEquals(2, DiagnosticBridge.snapshots.value.size)
        assertEquals(5.0, DiagnosticBridge.snapshots.value.first().values["network_count"]!!, 0.0)
    }

    @Test fun oldSnapshotsAreExcluded() {
        DiagnosticBridge.publish(DiagnosticSource.NFC, mapOf("tag_present" to 1.0), 100)
        assertEquals(1, DiagnosticBridge.fresh(DiagnosticBridge.snapshots.value, 200).size)
        assertTrue(DiagnosticBridge.fresh(DiagnosticBridge.snapshots.value, 900101).isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun unexpectedFieldsRejected() {
        DiagnosticBridge.publish(DiagnosticSource.BLE, mapOf("address" to 1.0), 100)
    }

    @Test(expected = IllegalArgumentException::class)
    fun nonFiniteReadingsRejected() {
        DiagnosticBridge.publish(DiagnosticSource.SENSORS, mapOf("pressure_hpa" to Double.NaN), 100)
    }

    @Test fun clearingRemovesSharedSnapshots() {
        DiagnosticBridge.publish(DiagnosticSource.WIFI, mapOf("network_count" to 2.0), 100)
        DiagnosticBridge.clear()
        assertTrue(DiagnosticBridge.snapshots.value.isEmpty())
    }
}
