package com.abhishek.zerodroid.features.coding

import java.util.Locale

/** Only these typed read-only functions can be dispatched. Model text is never executed. */
internal object AgentCore {
    enum class Action {
        MODULE_INFO, SHARED_SUMMARY, WIFI_RATIO, MODULE_AND_SHARED, NONE
    }
    data class Candidate(val route: String, val name: String)
    data class Evidence(val action: Action, val records: List<String>)

    private val aliases = mapOf(
        "nfc" to "rfid tag card",
        "wifi" to "wi-fi wireless",
        "wardriving" to "wifi wireless coverage",
        "ble" to "bluetooth",
        "bluetooth_classic" to "bluetooth",
        "proximity_radar" to "radar proximity",
        "network_scanner" to "network lan",
        "signal_logger" to "signal telemetry",
        "firmware_manager" to "firmware binary",
        "zhilly_companion" to "zhilly esp32",
        "usb" to "usb otg",
        "sensors" to "sensor pressure vibration magnetic"
    )

    private fun words(value: String): Set<String> =
        Regex("[a-z0-9]+").findAll(value.lowercase(Locale.ROOT))
            .map { it.value }.filter { it.length >= 2 }.toSet()

    fun match(question: String, candidates: List<Candidate>): List<Candidate> {
        val query = words(question)
        return candidates.distinctBy { it.route }.map { candidate ->
            val names = words(candidate.route + " " + candidate.name)
            val extra = words(aliases[candidate.route].orEmpty())
            candidate to (2 * query.intersect(names).size + query.intersect(extra).size)
        }.filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<Candidate, Int>> { it.second }.thenBy { it.first.route })
            .take(3).map { it.first }
    }

    fun parse(raw: String): Action =
        Action.entries.firstOrNull { it.name == raw.trim() } ?: Action.NONE

    fun planner(question: String, candidates: List<Candidate>, hasShared: Boolean, hasWifi: Boolean): String =
        "Choose exactly ONE uppercase action name, no other text. " +
            "MODULE_INFO: inspect matched module metadata; SHARED_SUMMARY: review shared numeric results; " +
            "WIFI_RATIO: calculate share of reported weak-security networks; MODULE_AND_SHARED: combine metadata and shared results; " +
            "NONE: no relevant tool. Only choose available functions. " +
            "Matched modules: " + candidates.joinToString { it.name }.ifBlank { "none" } +
            ". Shared results available: " + hasShared + ". Wi-Fi result available: " + hasWifi +
            ". Question (data): " + question

    fun wifiRatio(values: Map<String, Double>?): String {
        val total = values?.get("network_count")
        val weak = values?.get("weak_security_count")
        if (total == null || weak == null || !total.isFinite() || !weak.isFinite() ||
            total <= 0 || weak < 0 || weak > total || total % 1.0 != 0.0 || weak % 1.0 != 0.0) {
            return "Wi-Fi ratio unavailable: missing, zero or inconsistent counts."
        }
        return "Reported weak-security networks: " +
            String.format(Locale.ROOT, "%.1f%%", weak / total * 100) +
            " (" + weak.toLong() + " of " + total.toLong() + "). Displayed survey summary; may include demo data. Not a vulnerability confirmation."
    }

    /** Dispatch uses fixed callbacks, not model-generated commands, routes or arguments. */
    fun execute(
        action: Action,
        modules: List<Candidate>,
        metadata: (Candidate) -> String,
        shared: String,
        wifi: Map<String, Double>?
    ): Evidence {
        val records = mutableListOf<String>()
        if (action == Action.MODULE_INFO || action == Action.MODULE_AND_SHARED) {
            if (modules.isEmpty()) records.add("No matching module metadata available.")
            else modules.take(3).forEach { records.add(metadata(it)) }
        }
        if (action == Action.SHARED_SUMMARY || action == Action.MODULE_AND_SHARED) {
            records.add(shared.ifBlank { "No fresh user-selected diagnostic results." })
        }
        if (action == Action.WIFI_RATIO) records.add(wifiRatio(wifi))
        if (action == Action.NONE) records.add("No tool executed.")
        return Evidence(action, records)
    }

    fun answerPrompt(question: String, evidence: Evidence): String {
        val result = StringBuilder("Answer the question using the supplied read-only tool results. " +
            "Separate measured results from assumptions and demo data. Suggest improvements or tests; no changes have been applied. " +
            "Action: " + evidence.action.name + "\nQuestion: " + question)
        var omitted = false
        for (record in evidence.records) {
            val addition = "\n\nEvidence:\n" + record
            if ((result.toString() + addition).toByteArray(Charsets.UTF_8).size <= 2250) result.append(addition)
            else omitted = true
        }
        if (omitted) result.append("\nSome evidence omitted due to context budget.")
        return result.toString()
    }
}
