package com.abhishek.zerodroid.features.nfc.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class NfcVScanQualityTest {
    @Test fun olderUnavailableResultsRemainUnknown() {
        assertEquals(NfcVScanQuality.Outcome.UNAVAILABLE,
            NfcVScanQuality.outcome("Unavailable — hold tag steady and scan again", false))
        assertEquals(NfcVScanQuality.Outcome.UNAVAILABLE, NfcVScanQuality.outcome(null, false))
    }

    @Test fun categoriesDoNotInferProtection() {
        assertEquals(NfcVScanQuality.Outcome.LOST_CONNECTION,
            NfcVScanQuality.outcome(NfcVScanQuality.LOST, false))
        assertEquals(NfcVScanQuality.Outcome.COMMUNICATION_FAILURE,
            NfcVScanQuality.outcome(NfcVScanQuality.IO, false))
        assertEquals(NfcVScanQuality.Outcome.NOT_INTERPRETED,
            NfcVScanQuality.outcome(NfcVScanQuality.UNRECOGNIZED, false))
        assertEquals(NfcVScanQuality.Outcome.REPORTED_INFO,
            NfcVScanQuality.outcome(NfcVScanQuality.OTHER, true))
    }

    @Test fun countsOnlyNfcVObservations() {
        fun tag(tech: String, status: String?) = NfcTagInfo(
            uid = "", techList = listOf(tech), atqa = null, sak = null,
            tagType = "Test", inspection = NfcInspection(systemInfoStatus = status))
        val counts = NfcVScanQuality.summarize(listOf(
            tag("NfcV", NfcVScanQuality.LOST),
            tag("android.nfc.tech.NfcV", NfcVScanQuality.IO),
            tag("NfcA", null)))
        assertEquals(2, counts.values.sum())
        assertEquals(1, counts[NfcVScanQuality.Outcome.LOST_CONNECTION])
        assertEquals(1, counts[NfcVScanQuality.Outcome.COMMUNICATION_FAILURE])
    }
}
