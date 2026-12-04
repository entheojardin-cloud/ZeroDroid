package com.abhishek.zerodroid.features.celltower.domain

import org.junit.Assert.*
import org.junit.Test

class CellSignalDiagnosticsTest {
    @Test fun rejectsUnavailablePower() {
        assertFalse(CellSignalDiagnostics.validPower(Int.MAX_VALUE))
        assertFalse(CellSignalDiagnostics.validPower(0))
        assertTrue(CellSignalDiagnostics.validPower(-105))
        assertNull(CellSignalDiagnostics.quality(CellType.LTE, Int.MAX_VALUE))
    }
    @Test fun labelsReferenceSignalMeasurements() {
        assertEquals("RSRP", CellSignalDiagnostics.metric(CellType.LTE))
        assertEquals("SS-RSRP", CellSignalDiagnostics.metric(CellType.NR))
        assertEquals("Strong", CellSignalDiagnostics.quality(CellType.LTE, -85))
        assertEquals("Weak", CellSignalDiagnostics.quality(CellType.NR, -110))
        assertNull(CellSignalDiagnostics.quality(CellType.GSM, -85))
    }
    @Test fun convertsNrReferenceRaster() {
        assertEquals(3500.01, requireNotNull(CellSignalDiagnostics.nrReferenceMhz(633334)), 0.001)
        assertEquals(3000.0, requireNotNull(CellSignalDiagnostics.nrReferenceMhz(600000)), 0.001)
        assertEquals(24250.08, requireNotNull(CellSignalDiagnostics.nrReferenceMhz(2016667)), 0.001)
        assertNull(CellSignalDiagnostics.nrReferenceMhz(Int.MAX_VALUE))
    }
}
