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
    @Test fun emptyHistoryIsSafe() {
        assertEquals("", NfcInspectionReport.historyCsv(emptyList()))
        assertEquals(0, JSONObject(NfcInspectionReport.historyJson(emptyList())).getInt("report_count"))
    }
    @Test fun csvNeutralizesFormulaPrefixes() {
        val report = NfcInspectionReport.csv(tag.copy(tagType = "=1+1"))
        assertTrue(report.contains("'=1+1"))
    }
}
