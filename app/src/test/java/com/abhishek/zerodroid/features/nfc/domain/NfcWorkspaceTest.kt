package com.abhishek.zerodroid.features.nfc.domain

import org.junit.Assert.*
import org.junit.Test

class NfcWorkspaceTest {
    @Test fun offlineToolsRemainAvailable() {
        assertEquals(listOf(NfcWorkspace.Section.HOME, NfcWorkspace.Section.SESSIONS,
            NfcWorkspace.Section.HARDWARE, NfcWorkspace.Section.FILES), NfcWorkspace.available(false))
        assertEquals(NfcWorkspace.Section.HOME, NfcWorkspace.resolve(NfcWorkspace.Section.LAB, false))
        assertEquals(NfcWorkspace.Section.SCAN, NfcWorkspace.resolve(NfcWorkspace.Section.SCAN, true))
    }
    @Test fun sharedTechnologiesAreCanonicalAndRestricted() {
        assertEquals(listOf("Ndef", "NfcV"), NfcWorkspace.sanitizedTechnologies(listOf(
            "android.nfc.tech.NfcV", "NfcV", "Ndef", "private-identifier", "UNKNOWN")))
        assertTrue(NfcWorkspace.sanitizedTechnologies(listOf("unknown")).isEmpty())
    }
}
