package com.abhishek.zerodroid.features.nfc.domain

import org.junit.Assert.*
import org.junit.Test

class NfcResearchSessionsTest {
    @Test fun onlyCanonicalCapabilityLabelsAreSaved() {
        val reading = NfcResearchSessions.capture(listOf("android.nfc.tech.NfcA", "IsoDep", "Ndef", "PRIVATE"))
        assertEquals(listOf("NFC-A"), reading.families)
        assertTrue(reading.isoDep)
        val sessions = listOf(NfcResearchSessions.Session(listOf(reading)))
        val encoded = NfcResearchSessions.encode(sessions)
        assertFalse(encoded.contains("PRIVATE"))
        assertEquals(sessions, NfcResearchSessions.decode(encoded))
    }

    @Test fun compareOnlyReportedCapabilities() {
        val a = NfcResearchSessions.capture(listOf("NfcA", "Ndef"))
        val b = NfcResearchSessions.capture(listOf("NfcB", "IsoDep"))
        val diff = NfcResearchSessions.compare(a, b)
        assertEquals(listOf("NFC-B"), diff.added)
        assertEquals(listOf("NFC-A"), diff.removed)
        assertTrue(diff.ndefChanged)
        assertTrue(diff.transportChanged)
        assertFalse(NfcResearchSessions.compare(a, a).transportChanged)
    }

    @Test fun limitsAndSchemaAreEnforced() {
        assertThrows(IllegalArgumentException::class.java) {
            NfcResearchSessions.encode(List(11) { NfcResearchSessions.Session() })
        }
        assertThrows(IllegalArgumentException::class.java) {
            NfcResearchSessions.decode("{\"schema\":2,\"sessions\":[]}")
        }
        assertEquals(emptyList<NfcResearchSessions.Session>(), NfcResearchSessions.decode(NfcResearchSessions.encode(emptyList())))
    }
}
