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

    @Test fun interfaceInventoryUsesDescriptorsOnly() {
        val inventory = ExternalReaderAssessment.inventory(listOf(
            ExternalReaderAssessment.InterfaceShape(0x0B, 3),
            ExternalReaderAssessment.InterfaceShape(0xFF, 2),
            ExternalReaderAssessment.InterfaceShape(3, 1)
        ))
        assertEquals(1, inventory.smartCardInterfaces)
        assertEquals(1, inventory.vendorInterfaces)
        assertEquals(6, inventory.totalEndpoints)
        assertEquals(0, ExternalReaderAssessment.inventory(emptyList()).totalEndpoints)
    }

    @Test fun usbIdentifiersHaveFourHexDigits() {
        assertEquals("000A", ExternalReaderAssessment.hexId(10))
        assertEquals("FFFF", ExternalReaderAssessment.hexId(65535))
    }
}
