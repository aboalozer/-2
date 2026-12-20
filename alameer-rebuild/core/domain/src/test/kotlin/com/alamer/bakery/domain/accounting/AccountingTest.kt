package com.alamer.bakery.domain.accounting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountingTest {

    @Test
    fun branchDailyStatementReferenceCase() {
        val statement = BranchDailyStatementCalculation.calculate(
            openingQty = 20,
            incomingQty = 100,
            closingActualQty = 30,
            wasteQty = 5,
            dailyRetailPrice = 10,
            branchExpenses = 50,
            actualCash = 780,
        )
        assertEquals(85L, statement.consumed)
        assertEquals(850L, statement.sales)
        assertEquals(800L, statement.expected)
        assertEquals(20L, statement.diff)
        assertTrue(statement.actualCashEntered)

        val second = BranchDailyStatementCalculation.calculate(20, 100, 30, 5, 10, 50, 790)
        assertEquals(10L, second.diff)
    }

    @Test
    fun branchDailyStatementDistinguishesMissingCashFromExplicitZero() {
        val missing = BranchDailyStatementCalculation.calculate(20, 100, 30, 5, 10, 50, null)
        val zero = BranchDailyStatementCalculation.calculate(20, 100, 30, 5, 10, 50, 0)
        assertFalse(missing.actualCashEntered)
        assertEquals(null, missing.diff)
        assertTrue(zero.actualCashEntered)
        assertEquals(800L, zero.diff)
    }

    @Test
    fun stocktakeDifferenceLabelsAndSign() {
        val deficit = StocktakeDifferenceCalculation.calculate(85, 80)
        assertEquals(5L, deficit.diff)
        assertEquals("عجز", deficit.label)
        val surplus = StocktakeDifferenceCalculation.calculate(80, 85)
        assertEquals(-5L, surplus.diff)
        assertEquals("زيادة", surplus.label)
    }

    @Test
    fun fixedDiscountAcceptsZeroAndExactLineTotal() {
        assertEquals(1000L, (FixedDiscount.validate(1000, 0) as DomainResult.Success).value)
        assertEquals(0L, (FixedDiscount.validate(1000, 1000) as DomainResult.Success).value)
        assertEquals(700L, (FixedDiscount.validate(1000, FixedDiscount.DiscountInput.FixedAmount(300)) as DomainResult.Success).value)
    }

    @Test
    fun fixedDiscountRejectsNegativeExcessAndPercentage() {
        assertEquals("DISCOUNT-NEGATIVE", (FixedDiscount.validate(1000, -1) as DomainResult.Failure).code)
        assertEquals("DISCOUNT-EXCEEDS-LINE", (FixedDiscount.validate(1000, 1001) as DomainResult.Failure).code)
        assertEquals("DISCOUNT-PERCENTAGE", (FixedDiscount.validate(1000, FixedDiscount.DiscountInput.Percentage(10)) as DomainResult.Failure).code)
    }

    @Test
    fun discountDoesNotTouchStockOrAcc01() {
        val net = (FixedDiscount.validate(5000, 500) as DomainResult.Success).value
        assertEquals(4500L, net)
        assertEquals(0L, Acc01ExpectedCash.productionExpenseTotal(
            listOf(ProductionEntryCashInputs(extraAmount = 0, packingAmount = 0, entryDate = "2026-12-19"))
        ))
    }

    @Test
    fun previousBalanceOnlyShowsWhenEnabledAndNonZero() {
        assertFalse(PreviousBalanceDisplay.shouldShow(0, true))
        assertFalse(PreviousBalanceDisplay.shouldShow(100, false))
        assertTrue(PreviousBalanceDisplay.shouldShow(-100, true))
    }

    @Test
    fun creditSaleUsesApprovedLabelOnly() {
        assertEquals("آجل", (CreditLabel.requireCreditSaleLabel("آجل") as DomainResult.Success).value)
        assertEquals("CREDIT-LABEL", (CreditLabel.requireCreditSaleLabel("دين") as DomainResult.Failure).code)
    }

    @Test
    fun acc01ExpectedCashUsesOnlyExtraAndPacking() {
        val entries = listOf(
            ProductionEntryCashInputs(100, 30, "2026-12-18"),
            ProductionEntryCashInputs(0, 20, "2026-12-19"),
        )
        assertEquals(150L, Acc01ExpectedCash.productionExpenseTotal(entries))
        val expenses = (Acc01ExpectedCash.productionExpenses(entries) as DomainResult.Success).value
        assertEquals(4, expenses.size)
        assertEquals(listOf("2026-12-18", "2026-12-18", "2026-12-19", "2026-12-19"), expenses.map { it.expenseDate })
        assertEquals(listOf("production_extra", "production_packing", "production_extra", "production_packing"), expenses.map { it.sourceType })
    }

    @Test
    fun acc01RejectsNegativeAmounts() {
        val result = Acc01ExpectedCash.productionExpenses(listOf(ProductionEntryCashInputs(-1, 0, "2026-12-19")))
        assertEquals("ACC-01-NEGATIVE", (result as DomainResult.Failure).code)
    }

    @Test
    fun h6IncludesOnlyApprovedActiveAdjustmentsOnOrBeforeAsOf() {
        val input = WorkerBalanceInput(
            workerId = "w1",
            wages = 1000,
            advances = 200,
            payments = 100,
            adjustments = listOf(
                WorkerAdjustment(50, 7, "active", "2026-12-18"),
                WorkerAdjustment(-500, 7, "active", "2026-12-19"),
                WorkerAdjustment(999, null, "active", "2026-12-18"),
                WorkerAdjustment(999, 7, "cancelled", "2026-12-18"),
                WorkerAdjustment(999, 7, "active", "2026-12-20"),
            ),
        )
        val balance = (WorkerH6.balance(input, "2026-12-19") as DomainResult.Success).value
        assertEquals(250L, balance.balance)
        assertEquals(250L, balance.dueToWorker)
        assertEquals(0L, balance.dueFromWorker)
    }

    @Test
    fun h6SeparatesDueToAndDueFromWithoutNetting() {
        val positive = (WorkerH6.balance(
            WorkerBalanceInput("w1", 1000, 100, 100, emptyList()), "2026-12-19"
        ) as DomainResult.Success).value
        val negative = (WorkerH6.balance(
            WorkerBalanceInput("w2", 100, 500, 100, emptyList()), "2026-12-19"
        ) as DomainResult.Success).value
        val totals = WorkerH6.totals(listOf(positive, negative))
        assertEquals(800L, totals.dueToWorkers)
        assertEquals(500L, totals.dueFromWorkers)
    }

    @Test
    fun h6DueFromIsAbsoluteNegativeBalance() {
        val balance = (WorkerH6.balance(
            WorkerBalanceInput("w1", 100, 300, 100, emptyList()), "2026-12-19"
        ) as DomainResult.Success).value
        assertEquals(-300L, balance.balance)
        assertEquals(0L, balance.dueToWorker)
        assertEquals(300L, balance.dueFromWorker)
    }

    @Test
    fun t11ContractCreatesNewAndReplaysExisting() {
        val create = (T11Idempotency.decide("req-1", "expenses", null) as DomainResult.Success).value
        assertTrue(create is T11Decision.Create)
        val existing = CreateRequestResult("req-1", "expenses", "42", "2026-12-19")
        val replay = (T11Idempotency.decide("req-1", "expenses", existing) as DomainResult.Success).value
        assertTrue(replay is T11Decision.Replay)
        assertEquals(existing, (replay as T11Decision.Replay).existing)
    }

    @Test
    fun t11ContractRejectsBlankOrMismatchedRequests() {
        assertEquals("T11-REQUEST-ID", (T11Idempotency.decide(" ", "expenses", null) as DomainResult.Failure).code)
        val mismatch = CreateRequestResult("other", "expenses", "42", "2026-12-19")
        assertEquals("T11-REQUEST-MISMATCH", (T11Idempotency.decide("req-1", "expenses", mismatch) as DomainResult.Failure).code)
    }

    @Test
    fun moneyUsesRiyal() {
        assertEquals("1,234 ريال", moneyRiyal(1234))
    }
}
