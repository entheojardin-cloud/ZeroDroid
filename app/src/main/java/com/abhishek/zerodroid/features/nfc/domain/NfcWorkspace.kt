package com.abhishek.zerodroid.features.nfc.domain

/** Navigation and intentionally limited inter-tool data sharing. */
internal object NfcWorkspace {
    enum class Section(val label: String, val detail: String, val liveRequired: Boolean = false) {
        HOME("Overview", "Start here and choose your next task."),
        SCAN("Scan & identify", "See what Android detected and export a diagnostic report.", true),
        LAB("Physical test lab", "Record controlled discovery trials on dedicated laboratory tags.", true),
        SESSIONS("Research notebooks", "Save and compare discovery summaries and export findings."),
        HARDWARE("USB hardware", "Check connected reader models and keep a local inventory."),
        FILES("Offline file analysis", "Explore your own files or fictional examples; no card data is transferred automatically.")
    }

    fun available(live: Boolean): List<Section> =
        Section.entries.filter { live || !it.liveRequired }

    fun resolve(section: Section, live: Boolean): Section =
        if (section.liveRequired && !live) Section.HOME else section

    private val approved = setOf("NfcA", "NfcB", "NfcF", "NfcV", "IsoDep", "Ndef", "NdefFormatable",
        "MifareClassic", "MifareUltralight", "NfcBarcode")

    fun sanitizedTechnologies(techs: List<String>): List<String> =
        techs.map { it.substringAfterLast('.') }.filter { it in approved }.distinct().sorted()
}
