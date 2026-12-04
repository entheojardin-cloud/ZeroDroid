package com.abhishek.zerodroid.features.celltower.domain

/** Reference signal quality is an indicative power estimate, not a speed or coverage guarantee. */
internal object CellSignalDiagnostics {
    fun validPower(dbm: Int): Boolean = dbm in -160..-20

    fun metric(type: CellType): String = when (type) {
        CellType.LTE -> "RSRP"
        CellType.NR -> "SS-RSRP"
        else -> "Signal power"
    }

    fun quality(type: CellType, dbm: Int): String? {
        if (!validPower(dbm) || (type != CellType.LTE && type != CellType.NR)) return null
        return when {
            dbm >= -90 -> "Strong"
            dbm >= -105 -> "Moderate"
            dbm >= -115 -> "Weak"
            else -> "Very weak"
        }
    }

    /** 3GPP NR global reference raster, not an operating-band identifier. */
    fun nrReferenceMhz(arfcn: Int): Double? = when (arfcn) {
        in 0..599999 -> arfcn * 0.005
        in 600000..2016666 -> 3000.0 + (arfcn - 600000) * 0.015
        in 2016667..3279165 -> 24250.08 + (arfcn - 2016667) * 0.06
        else -> null
    }
}
