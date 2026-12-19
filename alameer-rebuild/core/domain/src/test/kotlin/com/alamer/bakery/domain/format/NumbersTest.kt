package com.alamer.bakery.domain.format

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** اختبارات التنسيق والأرقام الغربية (متطلب الأرقام 0–9 وبلا float). */
class NumbersTest {

    @Test
    fun westernDigitsWithGrouping() {
        assertEquals("1,234,567", Numbers.formatInt(1234567))
        assertEquals("0", Numbers.formatInt(0))
        assertEquals("45", Numbers.formatInt(45))
    }

    @Test
    fun neverArabicIndicDigits() {
        val out = Numbers.formatInt(9876543210L)
        assertTrue("يجب أن تبقى الأرقام غربية: $out", out.all { it in '0'..'9' || it == ',' })
        val money = Money.money(1234)
        assertTrue(money.contains("1,234"))
        assertTrue(money.all { it in '0'..'9' || it == ',' || it == ' ' || it in 'أ'..'ي' || it == 'ـ' })
    }

    @Test
    fun moneyLabelIsRiyal() {
        assertEquals("1,234 ريال", Money.money(1234))
        assertEquals("0 ريال", Money.money(0))
    }

    @Test
    fun nonNegativeEnforced() {
        assertEquals(7L, Numbers.requireNonNegative(7, "الكمية"))
        try {
            Numbers.requireNonNegative(-1, "الكمية")
            fail("يجب رفض القيم السالبة")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("الكمية"))
        }
    }

    @Test
    fun positiveEnforced() {
        try {
            Numbers.requirePositive(0, "السعر")
            fail("يجب رفض الصفر هنا")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message!!.contains("السعر"))
        }
    }

    @Test
    fun signedForDifferences() {
        assertEquals("-20", Numbers.formatSigned(-20))
        assertEquals("20", Numbers.formatSigned(20))
        assertEquals("0", Numbers.formatSigned(0))
    }
}
