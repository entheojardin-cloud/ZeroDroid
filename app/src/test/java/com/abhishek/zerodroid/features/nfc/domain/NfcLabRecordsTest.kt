package com.abhishek.zerodroid.features.nfc.domain

import org.junit.Assert.*
import org.junit.Test

class NfcLabRecordsTest {
    @Test fun persistenceDisarmsPendingTrial() {
        val original = NfcLabRun(true, listOf(NfcLabOutcome.NFC_V_INFO))
        assertEquals(original.copy(armed = false), NfcLabRecords.decode(NfcLabRecords.encode(original)))
        assertEquals(NfcLabRun(), NfcLabRecords.decode(NfcLabRecords.encode(NfcLabRun())))
    }

    @Test fun invalidRecordsRejected() {
        assertTrue(runCatching { NfcLabRecords.decode("wrong") }.isFailure)
        assertTrue(runCatching { NfcLabRecords.decode("ZERODROID-LAB-1\ninvalid") }.isFailure)
        assertTrue(runCatching { NfcLabRecords.encode(NfcLabRun(trials = List(21) { NfcLabOutcome.OTHER_TECH })) }.isFailure)
    }

    @Test fun reliabilityDenominators() {
        val result = NfcLabRecords.reliability(NfcLabRun(trials = listOf(NfcLabOutcome.NFC_V_INFO,
            NfcLabOutcome.NFC_V_IO, NfcLabOutcome.OTHER_TECH, NfcLabOutcome.NO_OBSERVATION)))
        assertEquals("3 / 4 (75%)", result.discoveryRate)
        assertEquals("1 / 2 (50%)", result.metadataRate)
        assertEquals("Not measured", NfcLabRecords.reliability(NfcLabRun()).metadataRate)
    }

    @Test fun hardwareInventoryRoundTripAndDeduplication() {
        val first = NfcLabRecords.Hardware("1234:ABCD", ExternalReaderAssessment.Kind.SMART_CARD, 1, 3)
        val newer = first.copy(endpoints = 4)
        val merged = NfcLabRecords.merge(listOf(first), listOf(newer))
        assertEquals(listOf(newer), merged)
        assertEquals(merged, NfcLabRecords.decodeHardware(NfcLabRecords.encodeHardware(merged)))
        assertTrue(runCatching { first.copy(id = "serial") }.isFailure)
    }
}
