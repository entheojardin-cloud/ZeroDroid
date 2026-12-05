package com.abhishek.zerodroid.features.nfc.domain

/** Bounded, versioned local records. Pending trials are never restored as armed. */
internal object NfcLabRecords {
    private const val LAB_HEADER = "ZERODROID-LAB-1"
    private const val USB_HEADER = "ZERODROID-USB-1"
    const val MAX_HARDWARE = 32

    fun encode(run: NfcLabRun): String {
        require(run.trials.size <= NfcLabExperiments.MAX_TRIALS)
        return (listOf(LAB_HEADER) + run.trials.map { it.name }).joinToString("\n")
    }

    fun decode(text: String): NfcLabRun {
        require(text.length <= 4096)
        val lines = text.split('\n')
        require(lines.firstOrNull() == LAB_HEADER)
        require(lines.size - 1 <= NfcLabExperiments.MAX_TRIALS)
        return NfcLabRun(trials = lines.drop(1).map { NfcLabOutcome.valueOf(it) })
    }

    data class Reliability(val trials: Int, val discovered: Int, val nfcV: Int, val info: Int) {
        private fun fraction(n: Int, d: Int): String =
            if (d == 0) "Not measured" else "$n / $d (" + ((100 * n + d / 2) / d) + "%)"
        val discoveryRate get() = fraction(discovered, trials)
        val metadataRate get() = fraction(info, nfcV)
    }

    fun reliability(run: NfcLabRun): Reliability {
        val count = NfcLabExperiments.counts(run)
        val total = run.trials.size
        val discovered = total - count.getValue(NfcLabOutcome.NO_OBSERVATION)
        return Reliability(total, discovered, discovered - count.getValue(NfcLabOutcome.OTHER_TECH),
            count.getValue(NfcLabOutcome.NFC_V_INFO))
    }

    data class Hardware(val id: String, val kind: ExternalReaderAssessment.Kind, val interfaces: Int, val endpoints: Int) {
        init {
            require(id.matches(Regex("[0-9A-F]{4}:[0-9A-F]{4}")))
            require(interfaces in 0..1024 && endpoints in 0..32768)
        }
    }

    fun merge(existing: List<Hardware>, observed: List<Hardware>): List<Hardware> =
        (observed + existing).distinctBy { it.id }.take(MAX_HARDWARE)

    fun encodeHardware(records: List<Hardware>): String {
        require(records.size <= MAX_HARDWARE && records.distinctBy { it.id }.size == records.size)
        return (listOf(USB_HEADER) + records.map { "${it.id},${it.kind.name},${it.interfaces},${it.endpoints}" }).joinToString("\n")
    }

    fun decodeHardware(text: String): List<Hardware> {
        require(text.length <= 8192)
        val lines = text.split('\n')
        require(lines.firstOrNull() == USB_HEADER && lines.size - 1 <= MAX_HARDWARE)
        val result = lines.drop(1).map {
            val fields = it.split(',')
            require(fields.size == 4)
            Hardware(fields[0], ExternalReaderAssessment.Kind.valueOf(fields[1]), fields[2].toInt(), fields[3].toInt())
        }
        require(result.distinctBy { it.id }.size == result.size)
        return result
    }
}
