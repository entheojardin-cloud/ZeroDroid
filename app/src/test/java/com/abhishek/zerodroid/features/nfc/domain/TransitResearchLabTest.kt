package com.abhishek.zerodroid.features.nfc.domain

import org.junit.Assert.*
import org.junit.Test

class TransitResearchLabTest {
    @Test fun modelsHaveDistinctAuthoritiesAndCompleteFlows() {
        val models = TransitResearchLab.Architecture.entries
        assertEquals(3, models.size)
        assertEquals(models.size, models.map { it.authority }.distinct().size)
        assertTrue(models.all { it.flow.size == 3 && it.tradeoff.isNotBlank() })
    }

    @Test fun fictionalClassificationHasExactlyOneCorrectAnswer() {
        TransitResearchLab.examples.forEachIndexed { i, example ->
            val correct = TransitResearchLab.Architecture.entries.filter { TransitResearchLab.isCorrect(i, it) }
            assertEquals(listOf(example.architecture), correct)
        }
        assertFalse(TransitResearchLab.isCorrect(-1, TransitResearchLab.Architecture.CARD_BASED))
        assertFalse(TransitResearchLab.isCorrect(99, TransitResearchLab.Architecture.CARD_BASED))
    }

    @Test fun technologyAndConceptDescriptionsArePresent() {
        assertEquals(4, TransitResearchLab.technologies.size)
        assertEquals(6, TransitResearchLab.concepts.size)
        assertTrue(TransitResearchLab.technologies.all { it.detail.isNotBlank() })
        assertTrue(TransitResearchLab.concepts.all { it.detail.isNotBlank() })
    }
}
