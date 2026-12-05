package com.abhishek.zerodroid.features.nfc.domain

/** Conceptual models only. No real operator formats, credentials, commands or card I/O. */
internal object TransitResearchLab {
    enum class Architecture(val label: String, val authority: String, val flow: List<String>, val tradeoff: String) {
        CARD_BASED("Card-based", "Card and operator-defined validation rules",
            listOf("Present credential", "Reader validates permitted travel data", "Operator reconciles events"),
            "Can support offline decisions; consistent state and later reconciliation matter."),
        ACCOUNT_BASED("Account-based", "Operator account and back-office rules",
            listOf("Present credential", "Reader identifies account reference", "Back office determines fare and records event"),
            "Centralized fare rules; connectivity, privacy and offline fallback need careful design."),
        HYBRID("Hybrid", "Operator account plus limited local state",
            listOf("Present credential", "Reader applies authorized local policy", "Back office reconciles events"),
            "Balances availability and central management; synchronization is a design concern.")
    }

    data class Technology(val name: String, val detail: String)
    val technologies = listOf(
        Technology("NFC-A / NFC-B", "13.56 MHz contactless signaling families. A technology label alone does not identify a fare product."),
        Technology("NFC-F", "FeliCa signaling family. The phone and credential must both support the relevant technology."),
        Technology("NFC-V", "ISO 15693 vicinity technology. Its presence does not establish a particular ticketing architecture."),
        Technology("ISO-DEP", "Transport over compatible contactless technologies; not proof of a card's application or authorization.")
    )

    data class Concept(val title: String, val detail: String)
    val concepts = listOf(
        Concept("Credential reference", "Associates a presented credential with authorized travel information. It is not proof of identity on its own."),
        Concept("Travel entitlement", "An operator-defined right to travel, such as a pass or journey authorization."),
        Concept("Transaction counter", "An abstract sequence indicator used to reason about event ordering. Its meaning depends on the system."),
        Concept("Integrity and authenticity", "Controls distinguish authorized state from accidental or unauthorized changes."),
        Concept("Reconciliation", "Operator processes compare recorded events with expected state and resolve exceptions."),
        Concept("Data minimization", "Collect only necessary information and avoid retaining identifiers or travel histories without authorization.")
    )

    data class Example(val label: String, val architecture: Architecture, val description: String)
    val examples = listOf(
        Example("Fictional City A", Architecture.CARD_BASED, "A classroom model in which the presented credential carries travel entitlement information."),
        Example("Fictional City B", Architecture.ACCOUNT_BASED, "A classroom model in which the credential refers to an operator-managed account."),
        Example("Fictional City C", Architecture.HYBRID, "A classroom model using a centralized account and permitted local decisions.")
    )

    fun isCorrect(exampleIndex: Int, architecture: Architecture): Boolean =
        examples.getOrNull(exampleIndex)?.architecture == architecture
}
