package com.abhishek.zerodroid.features.nfc.domain

/** Descriptive reporting only; does not issue NFC commands or identify individual cards. */
internal object NfcVScanQuality {
    const val REPORTED = "Reported by tag"
    const val UNRECOGNIZED = "Unsupported or unrecognized response"
    const val LAYOUT = "Unsupported UID layout"
    const val LOST = "Tag connection lost"
    const val IO = "Communication failed (cause not established)"
    const val DENIED = "Android access denied"
    const val OTHER = "Inspection unavailable (cause not established)"

    enum class Outcome(val label: String) {
        REPORTED_INFO("System information reported"),
        LOST_CONNECTION("Tag connection lost"),
        COMMUNICATION_FAILURE("Communication failure"),
        NOT_INTERPRETED("Response or layout not interpreted"),
        UNAVAILABLE("Unavailable or not recorded")
    }

    fun outcome(status: String?, hasInfo: Boolean): Outcome = when {
        hasInfo -> Outcome.REPORTED_INFO
        status == LOST -> Outcome.LOST_CONNECTION
        status == IO -> Outcome.COMMUNICATION_FAILURE
        status == UNRECOGNIZED || status == LAYOUT -> Outcome.NOT_INTERPRETED
        else -> Outcome.UNAVAILABLE
    }

    fun summarize(tags: List<NfcTagInfo>): Map<Outcome, Int> {
        val readings = tags.filter { tag -> tag.techList.any { it.substringAfterLast('.') == "NfcV" } }
        return Outcome.entries.associateWith { result ->
            readings.count { outcome(it.inspection.systemInfoStatus, it.inspection.systemInfo != null) == result }
        }
    }

    const val LIMITATION = "Counts describe saved NFC-V observations, not all attempted taps or unique cards. Missing information does not establish encryption, protection or a vulnerability."
}
