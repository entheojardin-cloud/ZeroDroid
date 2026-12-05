package com.abhishek.zerodroid.features.nfc.domain

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class NfcResearchReviewTest {
    @Test fun emptyAndSingleAreInsufficient() {
        assertEquals("Insufficient observations", NfcResearchReview.assess(NfcResearchSessions.Session()).status)
        val reading = NfcResearchSessions.capture(listOf("NfcA"))
        assertEquals("Insufficient observations", NfcResearchReview.assess(NfcResearchSessions.Session(listOf(reading))).status)
    }

    @Test fun summariesCountAndCompareAllAdjacentObservations() {
        val a = NfcResearchSessions.capture(listOf("NfcA", "IsoDep", "Ndef"))
        val b = NfcResearchSessions.capture(listOf("NfcB"))
        val session = NfcResearchSessions.Session(listOf(a,a,b,a))
        val r = NfcResearchReview.assess(session)
        assertEquals(4,r.observations)
        assertEquals(3,r.signalingCounts["NFC-A"])
        assertEquals(3,r.ndefReported)
        assertEquals(3,r.isoDepReported)
        assertEquals(listOf(2,3),r.changedTransitions.map { it.from })
        assertEquals("Reported capabilities varied",r.status)
        assertEquals("Reported capabilities consistent",NfcResearchReview.assess(NfcResearchSessions.Session(listOf(a,a))).status)
    }

    @Test fun reportsAreStructuredAndContainLimitations() {
        val obs = NfcResearchSessions.capture(listOf("NfcF", "PRIVATE"))
        val session = NfcResearchSessions.Session(listOf(obs))
        val text = NfcResearchReview.textReport(session)
        val json = JSONObject(NfcResearchReview.jsonReport(session))
        assertTrue(text.contains(NfcResearchReview.LIMITATION))
        assertFalse(text.contains("PRIVATE"))
        assertEquals(1,json.getInt("reportSchema"))
        assertEquals(1,json.getJSONArray("observations").length())
        assertEquals(NfcResearchReview.LIMITATION,json.getString("limitations"))
        assertFalse(json.toString().contains("PRIVATE"))
    }
}
