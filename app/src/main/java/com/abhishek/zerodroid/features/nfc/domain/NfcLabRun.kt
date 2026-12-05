package com.abhishek.zerodroid.features.nfc.domain

import java.security.MessageDigest

/** Only aggregate outcomes from explicitly armed trials. No identifiers or payloads. */
data class NfcLabRun(val armed: Boolean = false, val trials: List<NfcLabOutcome> = emptyList())

enum class NfcLabOutcome(val label: String) {
    NFC_V_INFO("NFC-V system information reported"),
    NFC_V_LOST("NFC-V connection lost"),
    NFC_V_IO("NFC-V communication failure"),
    NFC_V_UNINTERPRETED("NFC-V response not interpreted"),
    NFC_V_UNKNOWN("NFC-V information unavailable"),
    OTHER_TECH("Other NFC technology detected"),
    NO_OBSERVATION("No discovery observed (manual entry)")
}

internal object NfcLabExperiments {
    const val MAX_TRIALS = 20
    fun arm(run: NfcLabRun): NfcLabRun =
        if (run.armed || run.trials.size >= MAX_TRIALS) run else run.copy(armed = true)

    private fun append(run: NfcLabRun, outcome: NfcLabOutcome): NfcLabRun =
        if (!run.armed || run.trials.size >= MAX_TRIALS) run
        else NfcLabRun(trials = run.trials + outcome)

    fun noObservation(run: NfcLabRun): NfcLabRun = append(run, NfcLabOutcome.NO_OBSERVATION)

    fun discovery(run: NfcLabRun, info: NfcTagInfo): NfcLabRun {
        if (!run.armed) return run
        val outcome = if (info.techList.none { it.substringAfterLast('.') == "NfcV" }) NfcLabOutcome.OTHER_TECH
        else when (NfcVScanQuality.outcome(info.inspection.systemInfoStatus, info.inspection.systemInfo != null)) {
            NfcVScanQuality.Outcome.REPORTED_INFO -> NfcLabOutcome.NFC_V_INFO
            NfcVScanQuality.Outcome.LOST_CONNECTION -> NfcLabOutcome.NFC_V_LOST
            NfcVScanQuality.Outcome.COMMUNICATION_FAILURE -> NfcLabOutcome.NFC_V_IO
            NfcVScanQuality.Outcome.NOT_INTERPRETED -> NfcLabOutcome.NFC_V_UNINTERPRETED
            NfcVScanQuality.Outcome.UNAVAILABLE -> NfcLabOutcome.NFC_V_UNKNOWN
        }
        return append(run, outcome)
    }

    fun counts(run: NfcLabRun): Map<NfcLabOutcome, Int> =
        NfcLabOutcome.entries.associateWith { outcome -> run.trials.count { it == outcome } }

    data class IntegrityResult(val unchangedMatches: Boolean, val changedMatches: Boolean)
    /** Fixed fictional text fixtures only; never interacts with a card or a ticket format. */
    fun integrityExercise(): IntegrityResult {
        fun digest(text: String) = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        val reference = digest("ZERODROID LAB: SAMPLE A")
        return IntegrityResult(
            MessageDigest.isEqual(reference, digest("ZERODROID LAB: SAMPLE A")),
            MessageDigest.isEqual(reference, digest("ZERODROID LAB: SAMPLE B"))
        )
    }

    const val LIMITATION = "Manual trials are not proof of card identity, security, or a complete measurement of radio performance. No discovery can have many causes."

    fun report(run: NfcLabRun): String = buildString {
        appendLine("ZeroDroid physical NFC laboratory")
        appendLine("Recorded trials: ${run.trials.size}")
        counts(run).forEach { (outcome, count) -> appendLine("${outcome.label}: $count") }
        appendLine("Trial sequence:")
        run.trials.forEachIndexed { i, outcome -> appendLine("${i + 1}. ${outcome.label}") }
        appendLine(LIMITATION)
        appendLine("No card identifiers, memory contents, fare data or location included.")
    }
}
