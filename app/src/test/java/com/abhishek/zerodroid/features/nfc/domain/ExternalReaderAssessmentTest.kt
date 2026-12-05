package com.abhishek.zerodroid.features.nfc.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ExternalReaderAssessmentTest {
    @Test fun smartCardInterfaceTakesPriority() {
        assertEquals(ExternalReaderAssessment.Kind.SMART_CARD,
            ExternalReaderAssessment.classify(0, listOf(0xFF, 0x0B)))
        assertEquals(ExternalReaderAssessment.Kind.SMART_CARD,
            ExternalReaderAssessment.classify(0x0B, emptyList()))
    }

    @Test fun unknownInterfacesAreNotConfirmedReaders() {
        assertEquals(ExternalReaderAssessment.Kind.VENDOR_SPECIFIC,
            ExternalReaderAssessment.classify(0, listOf(0xFF)))
        assertEquals(ExternalReaderAssessment.Kind.OTHER,
            ExternalReaderAssessment.classify(0, listOf(3, 8)))
        assertEquals(ExternalReaderAssessment.Kind.OTHER,
            ExternalReaderAssessment.classify(0, emptyList()))
    }

    @Test fun usbIdentifiersHaveFourHexDigits() {
        assertEquals("000A", ExternalReaderAssessment.hexId(10))
        assertEquals("FFFF", ExternalReaderAssessment.hexId(65535))
    }
}
