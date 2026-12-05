package com.abhishek.zerodroid.features.nfc.domain

import org.json.JSONArray
import org.json.JSONObject

/** Descriptive consistency review of anonymized discovery summaries, not a credential security test. */
internal object NfcResearchReview {
    data class Transition(val from: Int, val to: Int, val difference: NfcResearchSessions.Difference)
    data class Review(val observations: Int, val signalingCounts: Map<String, Int>,
        val ndefReported: Int, val isoDepReported: Int, val noFamilyReported: Int,
        val changedTransitions: List<Transition>) {
        val status: String get() = when {
            observations < 2 -> "Insufficient observations"
            changedTransitions.isNotEmpty() -> "Reported capabilities varied"
            else -> "Reported capabilities consistent"
        }
    }
    const val LIMITATION = "Discovery metadata cannot verify card identity, cryptographic authenticity, fare data, access permissions or resistance to attacks. Variations can reflect different tags or reader behavior."

    fun assess(session: NfcResearchSessions.Session): Review {
        val readings = session.observations
        val transitions = readings.zipWithNext().mapIndexedNotNull { index, (before, after) ->
            val diff = NfcResearchSessions.compare(before, after)
            if (diff.added.isNotEmpty() || diff.removed.isNotEmpty() || diff.ndefChanged || diff.transportChanged)
                Transition(index + 1, index + 2, diff) else null
        }
        val counts = listOf("NFC-A", "NFC-B", "NFC-F", "NFC-V").associateWith { family ->
            readings.count { family in it.families }
        }
        return Review(readings.size, counts, readings.count { it.ndef == "NDEF technology reported" },
            readings.count { it.isoDep }, readings.count { it.families.isEmpty() }, transitions)
    }

    fun textReport(session: NfcResearchSessions.Session): String = buildString {
        val review = assess(session)
        appendLine("ZeroDroid NFC research report")
        appendLine("Source: explicitly saved Android discovery summaries")
        appendLine("Observations: ${review.observations}")
        appendLine("Consistency: ${review.status}")
        review.signalingCounts.forEach { (family, count) -> appendLine("$family: $count") }
        appendLine("NDEF reported: ${review.ndefReported}")
        appendLine("ISO-DEP reported: ${review.isoDepReported}")
        appendLine("No signaling family reported: ${review.noFamilyReported}")
        appendLine("Changed adjacent observations: ${review.changedTransitions.size}")
        appendLine()
        appendLine("Observations:")
        session.observations.forEachIndexed { i, obs ->
            appendLine("${i + 1}. ${obs.families.joinToString(", ").ifEmpty { "Not reported" }} | ${obs.ndef} | ISO-DEP reported: ${obs.isoDep}")
        }
        appendLine()
        appendLine(LIMITATION)
        appendLine("No raw card data, UID, location or fare information included.")
    }

    fun jsonReport(session: NfcResearchSessions.Session): String {
        val review = assess(session)
        val encoded = JSONObject(NfcResearchSessions.encode(listOf(session)))
        return JSONObject().put("reportSchema", 1)
            .put("source", "Saved Android discovery summaries")
            .put("observations", encoded.getJSONArray("sessions").getJSONArray(0))
            .put("consistency", review.status)
            .put("signalingCounts", JSONObject(review.signalingCounts))
            .put("ndefReported", review.ndefReported)
            .put("isoDepReported", review.isoDepReported)
            .put("noFamilyReported", review.noFamilyReported)
            .put("changedTransitions", JSONArray().apply {
                review.changedTransitions.forEach { change ->
                    put(JSONObject().put("from", change.from).put("to", change.to)
                        .put("added", JSONArray(change.difference.added)).put("removed", JSONArray(change.difference.removed))
                        .put("ndefChanged", change.difference.ndefChanged).put("transportChanged", change.difference.transportChanged))
                }
            }).put("limitations", LIMITATION).toString(2)
    }
}
