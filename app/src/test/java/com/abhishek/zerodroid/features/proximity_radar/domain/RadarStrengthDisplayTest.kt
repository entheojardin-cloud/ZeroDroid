package com.abhishek.zerodroid.features.proximity_radar.domain

import org.junit.Assert.*
import org.junit.Test

class RadarStrengthDisplayTest {
    @Test fun strongerSignalsPlotCloserToCenter() {
        assertTrue(ProximityCalculator.strengthRadius(-40) < ProximityCalculator.strengthRadius(-95))
    }
    @Test fun radiusIsBounded() {
        assertEquals(0.15f, ProximityCalculator.strengthRadius(-10), 0.001f)
        assertEquals(0.95f, ProximityCalculator.strengthRadius(-120), 0.001f)
    }
    @Test fun invalidReadingsAreRejected() {
        assertFalse(ProximityCalculator.validRssi(Int.MAX_VALUE))
        assertFalse(ProximityCalculator.validRssi(0))
        assertTrue(ProximityCalculator.validRssi(-75))
    }
}
