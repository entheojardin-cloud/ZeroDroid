package com.abhishek.zerodroid.features.nfc.domain

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class NfcInspectionReportTest {
    private val tag = NfcTagInfo(
        uid = "SECRET_UID",
        techList = listOf("NfcV"),
        atqa = null,
        sak = null,
        tagType = "NFC-V",
        ndefMessages = listOf(NdefParsedContent(NdefContentType.TEXT, "SECRET_PAYLOAD")),
        timestamp = 1234L,
        inspection = NfcInspection(
            normalizedUid = "SECRET_NORMALIZED_UID",
            manufacturer = "NXP",
            ndefPreviewHex = "SECRET_HEX",
            ndefPreviewAscii = "SECRET_ASCII",
            systemInfo = NfcVSystemInfo(blockCount = 28, blockSize = 4)
        )
    )
    @Test fun jsonKeepsMetadataWithoutIdentifiersOrPayloads() {
        val report = NfcInspectionReport.json(tag)
        assertFalse(report.contains("SECRET"))
        val parsed = JSONObject(report)
        assertEquals(112, parsed.getInt("reported_memory_bytes"))
        assertTrue(parsed.isNull("ndef_capacity_bytes"))
    }
    @Test fun csvKeepsMetadataWithoutIdentifiersOrPayloads() {
        val report = NfcInspectionReport.csv(tag)
        assertFalse(report.contains("SECRET"))
        assertTrue(report.contains("reported_memory_bytes"))
        assertTrue(report.contains("\"112\""))
    }
    @Test fun historyExportsAllScansWithoutSensitiveData() {
        val tags = listOf(tag, tag.copy(timestamp = 5678L, tagType = "=1+1"))
        val json = NfcInspectionReport.historyJson(tags)
        val parsed = JSONObject(json)
        assertFalse(json.contains("SECRET"))
        assertEquals(2, parsed.getInt("report_count"))
        assertEquals(5678L, parsed.getJSONArray("reports").getJSONObject(1).getLong("timestamp_ms"))
        val csv = NfcInspectionReport.historyCsv(tags)
        assertFalse(csv.contains("SECRET"))
        assertEquals(3, csv.trimEnd().lines().size)
        assertTrue(csv.contains("'=1+1"))
    }
    @Test fun protocolMetadataExcludesRawDiscoveryBytes() {
        val sample = tag.copy(
            techList = listOf("NfcB", "IsoDep", "NfcF"),
            inspection = tag.inspection.copy(protocol = NfcProtocolDetails(
                nfcBApplicationData = "SECRET_B",
                felicaManufacturerBytes = "SECRET_F",
                isoDepHigherLayerResponse = "SECRET_ISO",
                isoDepMaxTransceiveBytes = 261,
                isoDepExtendedApdu = false
            ))
        )
        val json = NfcInspectionReport.json(sample)
        assertFalse(json.contains("SECRET"))
        assertFalse(NfcInspectionReport.csv(sample).contains("SECRET"))
        val parsed = JSONObject(json)
        assertEquals(2, parsed.getInt("schema_version"))
        assertEquals(261, parsed.getInt("iso_dep_phone_transceive_limit_bytes"))
        assertFalse(parsed.getBoolean("iso_dep_phone_extended_apdu"))
        assertTrue(parsed.getString("protocol_families").contains("FeliCa"))
    }
    @Test fun protocolLabelsPreserveMultipleTechnologies() {
        val labels = NfcProtocolLabels.describe(listOf("android.nfc.tech.NfcB", "IsoDep", "NfcB", "NfcBarcode", "FutureTech"))
        assertEquals(listOf("NFC-B / ISO 14443-B", "ISO-DEP / ISO 14443-4", "NFC Barcode"), labels)
        assertTrue(NfcProtocolLabels.describe(emptyList()).isEmpty())
        assertNull(NfcProtocolLabels.hex(null))
        assertNull(NfcProtocolLabels.hex(byteArrayOf()))
        assertEquals("00 FF 80", NfcProtocolLabels.hex(byteArrayOf(0, -1, -128)))
    }
    @Test fun emptyHistoryIsSafe() {
        assertEquals("", NfcInspectionReport.historyCsv(emptyList()))
        assertEquals(0, JSONObject(NfcInspectionReport.historyJson(emptyList())).getInt("report_count"))
    }
    @Test fun csvNeutralizesFormulaPrefixes() {
        val report = NfcInspectionReport.csv(tag.copy(tagType = "=1+1"))
        assertTrue(report.contains("'=1+1"))
    }
}
