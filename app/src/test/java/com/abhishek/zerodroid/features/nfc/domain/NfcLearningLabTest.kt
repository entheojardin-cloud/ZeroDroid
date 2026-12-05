package com.abhishek.zerodroid.features.nfc.domain

import org.junit.Assert.*
import org.junit.Test

class NfcLearningLabTest {
    @Test fun lessonsHaveValidAnswers() {
        assertEquals(5, NfcLearningLab.lessons.size)
        NfcLearningLab.lessons.forEachIndexed { index, lesson ->
            assertTrue(lesson.correct in lesson.options.indices)
            assertTrue(NfcLearningLab.isCorrect(index, lesson.correct))
            assertFalse(NfcLearningLab.isCorrect(index, -1))
        }
        assertFalse(NfcLearningLab.isCorrect(-1, 0))
        assertFalse(NfcLearningLab.isCorrect(100, 0))
    }

    @Test fun syntheticTextRecordHasConsistentLengths() {
        val data = NfcLearningLab.textSample()
        assertEquals(0xD1, data[0].toInt() and 255)
        assertEquals(data.size, 3 + data[1].toInt() + data[2].toInt())
        assertEquals("T", String(data, 3, 1, Charsets.US_ASCII))
        val languageLength = data[4].toInt() and 63
        assertEquals("en", String(data, 5, languageLength, Charsets.US_ASCII))
        assertEquals("LAB", String(data, 5 + languageLength, data.size - 5 - languageLength, Charsets.US_ASCII))
        assertTrue(NfcLearningLab.fields.all { it.offset in data.indices })
        data[0] = 0
        assertEquals(0xD1, NfcLearningLab.textSample()[0].toInt() and 255)
    }
}
