package com.alamer.bakery.data.repository

import org.junit.Assert.assertThrows
import org.junit.Test

class M6ValidationTest {
    @Test
    fun branchNameMustNotBeBlank() {
        assertThrows(IllegalArgumentException::class.java) { M6Validation.requireName("   ") }
    }

    @Test
    fun transferAndWasteQuantitiesMustBePositive() {
        assertThrows(IllegalArgumentException::class.java) { M6Validation.requirePositiveQuantity(0) }
        M6Validation.requirePositiveQuantity(1)
    }

    @Test
    fun stocktakeQuantitiesCannotBeNegative() {
        assertThrows(IllegalArgumentException::class.java) { M6Validation.requireNonNegativeQuantity(-1) }
        M6Validation.requireNonNegativeQuantity(0)
    }

    @Test
    fun m6OperationsRequireLines() {
        assertThrows(IllegalArgumentException::class.java) { M6Validation.requireLinesNotEmpty(emptyList<Any>()) }
        M6Validation.requireLinesNotEmpty(listOf(1))
    }

    @Test
    fun onlyDraftStocktakesCanBeApproved() {
        M6Validation.requireDraftStatus("draft")
        assertThrows(IllegalArgumentException::class.java) { M6Validation.requireDraftStatus("approved") }
        assertThrows(IllegalArgumentException::class.java) { M6Validation.requireDraftStatus("closed") }
    }
}
