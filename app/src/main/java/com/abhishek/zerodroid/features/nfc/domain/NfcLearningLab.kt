package com.abhishek.zerodroid.features.nfc.domain

/** Offline educational content; samples are fabricated, never read from credentials. */
internal object NfcLearningLab {
    data class Lesson(val title: String, val explanation: String, val question: String,
        val options: List<String>, val correct: Int, val feedback: String)
    val lessons = listOf(
        Lesson("01 · RFID and NFC",
            "RFID is a family of radio identification technologies. NFC uses 13.56 MHz at short range. A phone's NFC controller does not automatically support low-frequency or UHF RFID.",
            "Can a phone's built-in NFC controller read every RFID frequency?",
            listOf("Yes, all bands", "No, support depends on hardware and protocol", "Only UHF"), 1,
            "NFC and RFID are related but not interchangeable. External hardware is needed for other bands."),
        Lesson("02 · Protocol families",
            "NFC-A and NFC-B correspond to distinct ISO 14443 signaling families. NFC-F uses FeliCa signaling. NFC-V corresponds to ISO 15693. ISO-DEP is a higher-level transport, not a frequency.",
            "Which term describes a transport layer rather than a radio frequency?",
            listOf("13.56 MHz", "125 kHz", "ISO-DEP"), 2,
            "A single tag may expose more than one technology through Android."),
        Lesson("03 · Identifiers and trust",
            "A tag identifier is metadata. Its length, formatting or reported technology cannot establish ownership, authenticity, or permission to use a system.",
            "Does seeing a UID prove a tag is authentic?",
            listOf("No", "Yes, always", "Only when it is printed in hex"), 0,
            "Authenticity requires the appropriate trusted verification process."),
        Lesson("04 · NDEF structure",
            "NFC Data Exchange Format organizes application data into records. A record has header flags, lengths, a type, and a payload. Plain-text records are useful for harmless educational examples.",
            "Which field contains the actual text and its language metadata?",
            listOf("Type length", "Payload", "Header flags"), 1,
            "The header describes the record; the payload contains its application data."),
        Lesson("05 · Read-only analysis",
            "A hex viewer displays bytes without changing their meaning. A hash fingerprints the bytes, and entropy describes their distribution, but neither alone proves a file's origin or encryption.",
            "What does a matching SHA-256 fingerprint establish in normal integrity checking?",
            listOf("The file is authorized", "The file is encrypted", "The bytes match the reference with extremely high confidence"), 2,
            "Integrity, authenticity and authorization are separate concepts.")
    )

    data class Field(val offset: Int, val label: String, val explanation: String)
    // One fabricated NDEF short text record containing the word LAB.
    fun textSample(): ByteArray = byteArrayOf(0xD1.toByte(), 1, 6, 0x54, 2, 0x65, 0x6E, 0x4C, 0x41, 0x42)

    val fields = listOf(
        Field(0, "Record header", "Single short well-known record."),
        Field(1, "Type length", "One byte of record type."),
        Field(2, "Payload length", "Six bytes of payload follow the type."),
        Field(3, "Record type", "ASCII T identifies a text record."),
        Field(4, "Text status", "UTF-8 text with a two-byte language code."),
        Field(5, "Language", "The next two bytes are the language code en."),
        Field(7, "Text", "The remaining three bytes spell LAB.")
    )

    fun isCorrect(lesson: Int, answer: Int): Boolean =
        lessons.getOrNull(lesson)?.let { answer == it.correct } ?: false
}
