package com.abhishek.zerodroid.features.nfc.domain

import org.junit.Assert.*
import org.junit.Test

class NfcCapabilityAssessmentTest {
    @Test fun discoversFamiliesWithoutDuplicatingLabels() {
        val result = NfcCapabilityAssessment.assess(listOf("android.nfc.tech.NfcA", "NfcA", "IsoDep", "Ndef"))
        assertEquals(listOf("NFC-A"), result.families)
        assertEquals("ISO-DEP reported", result.transport)
        assertEquals("NDEF technology reported", result.ndef)
        assertEquals(0, result.other)
    }

    @Test fun emptyAndUnknownAreNotTreatedAsUnsupported() {
        val empty = NfcCapabilityAssessment.assess(emptyList())
        assertTrue(empty.families.isEmpty())
        assertEquals("NDEF not reported", empty.ndef)
        assertEquals("ISO-DEP not reported", empty.transport)
        assertEquals(1, NfcCapabilityAssessment.assess(listOf("FutureTech")).other)
    }

    @Test fun formattingDoesNotImplyNdefAccess() {
        val result = NfcCapabilityAssessment.assess(listOf("NfcV", "NdefFormatable"))
        assertEquals(listOf("NFC-V"), result.families)
        assertEquals("Potentially formattable (not verified)", result.ndef)
    }
}
