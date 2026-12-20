package com.alamer.bakery.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class M7RepositoryTest {
    @Test
    fun attendanceStatusIsRestricted() {
        M7Validation.requireAttendanceStatus("present")
        M7Validation.requireAttendanceStatus("absent")
        M7Validation.requireAttendanceStatus("traveling")
        assertThrows(IllegalArgumentException::class.java) {
            M7Validation.requireAttendanceStatus("leave")
        }
    }

    @Test
    fun settlementExampleAdvancesMinusWagesIsNegativeTenThousand() {
        assertEquals(-10000, M7Validation.workerSettlementBalance(30000, 40000))
    }
}
