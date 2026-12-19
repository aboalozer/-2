package com.alamer.bakery.data.repository

import com.alamer.bakery.domain.accounting.WorkerAdjustment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RepositoryValidationTest {

    private fun sale(
        paymentMethod: String = "cash",
        creditLabel: String? = null,
        lines: List<SaleLineRequest> = listOf(SaleLineRequest(1, 10, 2, 100, 50)),
    ) = SaleRequest(
        requestId = "req-sale-1",
        invoiceNo = "INV-1",
        invoiceType = "retail",
        paymentMethod = paymentMethod,
        creditLabel = creditLabel,
        customerId = 1,
        invoiceDate = "2026-12-19",
        createdBy = 1,
        createdAt = "2026-12-19 12:00:00",
        paid = 0,
        creditUsed = 0,
        lines = lines,
    )

    @Test
    fun fixedDiscountMapsGrossToNetWithoutClipping() {
        val result = SaleRepositoryValidation.validate(sale(lines = listOf(SaleLineRequest(1, 10, 2, 100, 50))))
        val validated = (result as RepositoryResult.Success).value
        assertEquals(200L, validated.lines.single().grossLineTotal)
        assertEquals(150L, validated.lines.single().netLineTotal)
        assertEquals(150L, validated.invoiceTotal)
    }

    @Test
    fun excessDiscountIsRejected() {
        val result = SaleRepositoryValidation.validate(sale(lines = listOf(SaleLineRequest(1, 10, 1, 100, 101))))
        assertEquals("DISCOUNT-EXCEEDS-LINE", (result as RepositoryResult.Failure).code)
    }

    @Test
    fun negativeOrPercentageIsNotAcceptedByRepository() {
        assertEquals("DISCOUNT-NEGATIVE", (SaleRepositoryValidation.validate(
            sale(lines = listOf(SaleLineRequest(1, 10, 1, 100, -1)))
        ) as RepositoryResult.Failure).code)
    }

    @Test
    fun creditSaleRequiresApprovedAjilLabel() {
        val missing = SaleRepositoryValidation.validate(sale(paymentMethod = "debt"))
        assertEquals("CREDIT-LABEL", (missing as RepositoryResult.Failure).code)
        val wrong = SaleRepositoryValidation.validate(sale(paymentMethod = "debt", creditLabel = "دين"))
        assertEquals("CREDIT-LABEL", (wrong as RepositoryResult.Failure).code)
        assertTrue(SaleRepositoryValidation.validate(sale(paymentMethod = "debt", creditLabel = "آجل")) is RepositoryResult.Success)
    }

    @Test
    fun auditPayloadIsBuiltAndValidatedByPureJsonHelper() {
        val sale = (SaleRepositoryValidation.validate(sale()) as RepositoryResult.Success).value
        val payload = (SaleRepositoryValidation.auditPayload(sale) as RepositoryResult.Success).value
        assertTrue(payload.contains("\"currency\":\"ريال\""))
        assertTrue(payload.contains("\"net\":150"))
    }

    @Test
    fun productionRequiresAcc01NonNegativeInputs() {
        val request = productionRequest(extra = -1)
        assertEquals("ACC-01-NEGATIVE", (ProductionRepositoryValidation.validate(request) as RepositoryResult.Failure).code)
    }

    @Test
    fun productionAcceptsAcc01ExtraAndPacking() {
        assertTrue(ProductionRepositoryValidation.validate(productionRequest(extra = 100, packing = 30)) is RepositoryResult.Success)
    }

    @Test
    fun h6MappingKeepsDueSidesSeparate() {
        val result = WorkerLedgerRepositoryMapping.balances(
            listOf(
                WorkerLedgerRow("1", 1000, 100, 100, listOf(WorkerAdjustment(50, 7, "active", "2026-12-19"))),
                WorkerLedgerRow("2", 100, 500, 100, emptyList()),
            ),
            "2026-12-19",
        )
        val balances = (result as RepositoryResult.Success).value
        assertEquals(850L, balances[0].dueToWorker)
        assertEquals(0L, balances[0].dueFromWorker)
        assertEquals(0L, balances[1].dueToWorker)
        assertEquals(500L, balances[1].dueFromWorker)
    }

    @Test
    fun h6MappingIgnoresUnapprovedInactiveAndFutureAdjustments() {
        val result = WorkerLedgerRepositoryMapping.balances(
            listOf(
                WorkerLedgerRow(
                    "1",
                    1000,
                    200,
                    100,
                    listOf(
                        WorkerAdjustment(50, null, "active", "2026-12-19"),
                        WorkerAdjustment(50, 7, "voided", "2026-12-19"),
                        WorkerAdjustment(50, 7, "active", "2026-12-20"),
                    ),
                )
            ),
            "2026-12-19",
        )
        val balance = (result as RepositoryResult.Success).value.single()
        assertEquals(700L, balance.balance)
        assertEquals(700L, balance.dueToWorker)
    }

    private fun productionRequest(extra: Long, packing: Long = 0) = ProductionEntryRequest(
        requestId = "req-production-1",
        workerId = 1,
        productId = 1,
        entryDate = "2026-12-19",
        quantity = 10,
        unitId = 1,
        conversionRuleId = null,
        factorNum = null,
        factorDen = null,
        resultQuantity = 10,
        flourBags = 1,
        extraAmount = extra,
        packingAmount = packing,
        note = null,
        createdBy = 1,
        createdAt = "2026-12-19 12:00:00",
    )
}
