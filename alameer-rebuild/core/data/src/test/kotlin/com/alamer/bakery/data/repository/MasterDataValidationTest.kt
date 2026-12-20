package com.alamer.bakery.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class MasterDataValidationTest {
    @Test fun namesMustNotBeBlank() {
        assertThrows(IllegalArgumentException::class.java) { MasterDataValidation.requireName(" ") }
    }

    @Test fun pricesAndAmountsCannotBeNegative() {
        assertThrows(IllegalArgumentException::class.java) { MasterDataValidation.requireNonNegative(-1, "السعر") }
        MasterDataValidation.requireNonNegative(0, "السعر")
    }

    @Test fun positiveAmountsAreRequiredForFinancialRecords() {
        assertThrows(IllegalArgumentException::class.java) { MasterDataValidation.requirePositive(0, "المبلغ") }
        MasterDataValidation.requirePositive(1, "المبلغ")
    }

    @Test fun hexColorsAreValidated() {
        MasterDataValidation.requireHexColor("#205B44")
        assertThrows(IllegalArgumentException::class.java) { MasterDataValidation.requireHexColor("205B44") }
    }

    @Test fun namesAreTrimmedBeforeValidation() {
        assertEquals("عامل", MasterDataValidation.requireName("  عامل  "))
    }

    @Test fun hexColorsMayBeNullOrBlankForOptionalMasterData() {
        assertEquals(null, MasterDataValidation.requireHexColorOrNull(null))
        assertEquals(null, MasterDataValidation.requireHexColorOrNull(""))
    }

    @Test fun invalidHexColorsAreRejectedForOptionalMasterData() {
        assertThrows(IllegalArgumentException::class.java) {
            MasterDataValidation.requireHexColorOrNull("205B44")
        }
    }
}
