package com.abhishek.zerodroid.features.nfc.domain

import org.junit.Assert.*
import org.junit.Test

class NfcLabRunTest {
    private fun tag(tech: String, status: String? = null) =
        NfcTagInfo("PRIVATE-UID", listOf(tech), null, null, "Test",
            inspection = NfcInspection(systemInfoStatus = status))

    @Test fun onlyArmedTrialsRecordOneDiscovery() {
        val idle = NfcLabRun()
        assertEquals(idle, NfcLabExperiments.discovery(idle, tag("NfcV")))
        val armed = NfcLabExperiments.arm(idle)
        val result = NfcLabExperiments.discovery(armed, tag("NfcV", NfcVScanQuality.LOST))
        assertFalse(result.armed)
        assertEquals(listOf(NfcLabOutcome.NFC_V_LOST), result.trials)
        assertEquals(result, NfcLabExperiments.discovery(result, tag("NfcA")))
    }
    @Test fun manualNoObservationAndLimits() {
        var run = NfcLabRun()
        repeat(NfcLabExperiments.MAX_TRIALS) {
            run = NfcLabExperiments.noObservation(NfcLabExperiments.arm(run))
        }
        assertEquals(NfcLabExperiments.MAX_TRIALS, run.trials.size)
        assertEquals(run, NfcLabExperiments.arm(run))
        assertEquals(run, NfcLabExperiments.noObservation(run))
        assertEquals(NfcLabExperiments.MAX_TRIALS, NfcLabExperiments.counts(run)[NfcLabOutcome.NO_OBSERVATION])
    }
    @Test fun aggregateReportsDoNotIncludeUid() {
        val run = NfcLabExperiments.discovery(NfcLabExperiments.arm(NfcLabRun()), tag("NfcA"))
        assertEquals(listOf(NfcLabOutcome.OTHER_TECH), run.trials)
        assertFalse(NfcLabExperiments.report(run).contains("PRIVATE-UID"))
    }
    @Test fun fixtureIntegrity() {
        val result = NfcLabExperiments.integrityExercise()
        assertTrue(result.unchangedMatches)
        assertFalse(result.changedMatches)
    }
}
