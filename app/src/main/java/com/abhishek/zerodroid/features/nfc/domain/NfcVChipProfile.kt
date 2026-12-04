package com.abhishek.zerodroid.features.nfc.domain

internal object NfcVChipProfile {
    /** NXP SL2S2602 rev 4.2, table 8. Identification is not authentication. */
    fun identify(info: NfcInspection): String? {
        if (info.manufacturerCode != "04" || info.productCode != "01") return null
        val familyByte = info.normalizedUid?.split(":")?.getOrNull(3)?.toIntOrNull(16) ?: return null
        val geometry = info.systemInfo
        return when (familyByte and 0x18) {
            0x08 -> if (geometry?.blockCount == 80 && geometry.blockSize == 4) "NXP ICODE SLIX2 (likely SL2S2602)" else "NXP ICODE SLIX2 family (geometry unverified)"
            0x10 -> if (geometry?.blockCount == 80) "NXP ICODE family (conflicting geometry)" else "NXP ICODE SLIX family"
            0x00 -> if (geometry?.blockCount == 80) "NXP ICODE family (conflicting geometry)" else "NXP ICODE SLI family"
            else -> null
        }
    }
    fun isLikelySlix2(info: NfcInspection): Boolean =
        identify(info) == "NXP ICODE SLIX2 (likely SL2S2602)"

    /** Standard block lock status only; other access conditions are not established. */
    fun parseLockStatus(response: ByteArray, count: Int): List<Boolean?>? {
        if (count !in 1..256 || response.size != count + 1 || (response[0].toInt() and 1) != 0) return null
        return response.drop(1).map { status ->
            when (status.toInt() and 0xff) {
                0 -> false
                1 -> true
                else -> null
            }
        }
    }
}
