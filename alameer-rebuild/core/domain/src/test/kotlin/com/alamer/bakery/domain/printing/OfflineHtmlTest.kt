package com.alamer.bakery.domain.printing

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineHtmlTest {
    @Test
    fun invoiceUsesSavedShopInfoAndArabicPaymentMethod() {
        val html = OfflineHtml.invoice(
            InvoicePrintData("INV-1", "2026-01-01", "عميل", "debt",
                listOf(InvoicePrintLine("خبز", 2, 100, 200, 10)), 200, 0),
            shop = ShopPrintInfo("مخبز العامر", "العنوان", "050"),
        )
        assertTrue(html.contains("مخبز العامر"))
        assertTrue(html.contains("طريقة الدفع: آجل"))
        assertFalse(html.contains("نوع البيع"))
        assertTrue(html.contains("خصم ثابت: 10 ريال"))
        assertTrue(html.contains("@media print"))
    }

    @Test
    fun invoiceOmitsUnsavedShopInfoAndConditionalPreviousBalance() {
        val html = OfflineHtml.invoice(
            InvoicePrintData("INV-2", "2026-01-01", "عميل", "cash", emptyList(), 0, 0, 50),
            shop = ShopPrintInfo(null, null, null),
        )
        assertFalse(html.contains("الرصيد السابق"))
        assertFalse(html.contains("logo"))
        assertFalse(html.contains("placeholder"))
    }

    @Test
    fun reportsDistinguishNullCashAndAvoidDebtTerminology() {
        val branch = OfflineHtml.branchDaily(BranchDailyPrintData(1, 2, 3, 1, 0, 0, 0, 0, null, null))
        val statement = OfflineHtml.customerStatement(AccountStatementPrintData("عميل", "2026-01-01", "2026-01-31", 100, emptyList(), 100))
        val workers = OfflineHtml.workerLedger(WorkerLedgerPrintData("2026-01-31", listOf(WorkerPrintRow("عامل", 1, 40000, 30000, 0, 0))))
        assertTrue(branch.contains("لم يُدخل"))
        assertFalse(branch.contains("دين"))
        assertTrue(statement.contains("الرصيد الافتتاحي قبل الفترة"))
        assertTrue(workers.contains("باقي له"))
    }
}
