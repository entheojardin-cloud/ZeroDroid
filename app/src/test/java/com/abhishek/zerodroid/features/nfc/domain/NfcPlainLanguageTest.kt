package com.abhishek.zerodroid.features.nfc.domain

import org.junit.Assert.*
import org.junit.Test

class NfcPlainLanguageTest {
    @Test fun failureDoesNotImplyProtection() {
        assertTrue(NfcPlainLanguage.systemInfoMessage(null, false).contains("not proof"))
        assertTrue(NfcPlainLanguage.systemInfoMessage(NfcVScanQuality.IO, false).contains("unknown"))
        assertTrue(NfcPlainLanguage.systemInfoMessage(NfcVScanQuality.LOST, false).contains("connection was lost"))
    }
    @Test fun reportedInformationDoesNotImplyPermissions() {
        assertTrue(NfcPlainLanguage.systemInfoMessage(null, true).contains("does not establish"))
    }
    @Test fun familyDescriptionsUseCanonicalLabels() {
        assertTrue(NfcPlainLanguage.familyExplanation(listOf("android.nfc.tech.NfcV")).contains("ISO 15693"))
        assertTrue(NfcPlainLanguage.familyExplanation(listOf("unknown")).contains("not identified"))
    }
}
