package com.abhishek.zerodroid.features.nfc.domain

internal object NfcPlainLanguage {
    fun systemInfoMessage(status: String?, reported: Boolean): String = when {
        reported -> "The tag returned system information. This does not establish its access permissions."
        status == NfcVScanQuality.LOST -> "The connection was lost. Keep a dedicated test tag steady and try again."
        status == NfcVScanQuality.IO -> "Communication failed. The exact cause is unknown."
        status == NfcVScanQuality.DENIED -> "Android denied access. No conclusion about tag protection can be drawn."
        status == NfcVScanQuality.UNRECOGNIZED || status == NfcVScanQuality.LAYOUT ->
            "The response or identifier layout could not be interpreted."
        else -> "System information is unavailable. This is not proof of encryption or protection."
    }

    fun familyExplanation(techs: List<String>): String {
        val labels = NfcWorkspace.sanitizedTechnologies(techs)
        return when {
            "NfcV" in labels -> "NFC-V is a radio communication technology used by ISO 15693 tags."
            "NfcF" in labels -> "NFC-F is a radio communication technology associated with FeliCa."
            "NfcA" in labels || "NfcB" in labels -> "NFC-A and NFC-B describe how the phone communicates with a tag."
            else -> "Android reported discovery information, but a standard radio family is not identified here."
        }
    }
}
