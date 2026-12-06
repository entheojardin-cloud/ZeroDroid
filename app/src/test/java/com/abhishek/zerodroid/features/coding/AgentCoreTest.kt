package com.abhishek.zerodroid.features.coding

import org.junit.Assert.*
import org.junit.Test

class AgentCoreTest {
    private val candidates = listOf(
        AgentCore.Candidate("nfc", "NFC tools"),
        AgentCore.Candidate("proximity_radar", "Proximity radar"),
        AgentCore.Candidate("wifi", "Wi-Fi"),
        AgentCore.Candidate("ble", "BLE scanner")
    )

    @Test fun findsRelevantModules() {
        assertEquals(listOf("proximity_radar"), AgentCore.match("Why is radar blank?", candidates).map { it.route })
        assertEquals("ble", AgentCore.match("Bluetooth diagnostics", candidates).first().route)
        assertTrue(AgentCore.match("Explain recursion", candidates).isEmpty())
        assertEquals(3, AgentCore.match("NFC radar wifi BLE", candidates).size)
    }

    @Test fun rejectsUnknownOrMultipleActions() {
        assertEquals(AgentCore.Action.WIFI_RATIO, AgentCore.parse(" WIFI_RATIO\n"))
        assertEquals(AgentCore.Action.NONE, AgentCore.parse("WIFI_RATIO\nMODULE_INFO"))
        assertEquals(AgentCore.Action.NONE, AgentCore.parse("shell"))
    }

    @Test fun calculatesOnlyValidRatios() {
        assertTrue(AgentCore.wifiRatio(mapOf("network_count" to 8.0, "weak_security_count" to 2.0)).contains("25.0%"))
        assertTrue(AgentCore.wifiRatio(mapOf("network_count" to 0.0, "weak_security_count" to 0.0)).contains("unavailable"))
        assertTrue(AgentCore.wifiRatio(mapOf("network_count" to 2.0, "weak_security_count" to 3.0)).contains("unavailable"))
        assertTrue(AgentCore.wifiRatio(null).contains("unavailable"))
    }

    @Test fun noActionDoesNotInvokeMetadata() {
        val result = AgentCore.execute(AgentCore.Action.NONE, candidates, { error("Unexpected access") }, "", null)
        assertEquals(listOf("No tool executed."), result.records)
    }

    @Test fun executesOnlyThreeMetadataCallbacks() {
        var count = 0
        val result = AgentCore.execute(AgentCore.Action.MODULE_AND_SHARED, candidates, { count++; it.name }, "shared result", null)
        assertEquals(3, count)
        assertEquals(4, result.records.size)
    }

    @Test fun oversizedEvidenceIsOmitted() {
        val result = AgentCore.answerPrompt("Inspect", AgentCore.Evidence(AgentCore.Action.MODULE_INFO, listOf("X".repeat(3000), "Known record")))
        assertTrue(result.contains("Known record"))
        assertTrue(result.contains("omitted"))
        assertTrue(result.toByteArray(Charsets.UTF_8).size <= 2400)
    }
}
