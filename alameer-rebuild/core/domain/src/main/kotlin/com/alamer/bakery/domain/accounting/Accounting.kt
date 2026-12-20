package com.alamer.bakery.domain.accounting

import com.alamer.bakery.domain.format.Money

sealed interface DomainResult<out T> {
    data class Success<T>(val value: T) : DomainResult<T>
    data class Failure(val code: String, val message: String) : DomainResult<Nothing>
}

data class BranchDailyStatement(
    val consumed: Long,
    val sales: Long,
    val expected: Long,
    val diff: Long?,
    val actualCashEntered: Boolean,
)

object BranchDailyStatementCalculation {
    fun calculate(
        openingQty: Long,
        incomingQty: Long,
        closingActualQty: Long,
        wasteQty: Long,
        dailyRetailPrice: Long,
        branchExpenses: Long,
        actualCash: Long?,
    ): BranchDailyStatement {
        require(openingQty >= 0 && incomingQty >= 0 && closingActualQty >= 0 && wasteQty >= 0)
        require(dailyRetailPrice >= 0 && branchExpenses >= 0)
        require(actualCash == null || actualCash >= 0)
        require(openingQty + incomingQty >= closingActualQty + wasteQty) { "الكمية المستهلكة لا يمكن أن تكون سالبة" }
        val consumed = openingQty + incomingQty - closingActualQty - wasteQty
        val sales = consumed * dailyRetailPrice
        val expected = sales - branchExpenses
        return BranchDailyStatement(
            consumed = consumed,
            sales = sales,
            expected = expected,
            diff = actualCash?.let { expected - it },
            actualCashEntered = actualCash != null,
        )
    }
}

data class StocktakeDifference(val diff: Long) {
    val label: String get() = when {
        diff > 0 -> "عجز"
        diff < 0 -> "زيادة"
        else -> "مطابق"
    }
}

object StocktakeDifferenceCalculation {
    fun calculate(computedQty: Long, actualQty: Long): StocktakeDifference {
        require(computedQty >= 0 && actualQty >= 0)
        return StocktakeDifference(computedQty - actualQty)
    }
}

object FixedDiscount {
    sealed interface DiscountInput {
        data class FixedAmount(val amount: Long) : DiscountInput
        data class Percentage(val value: Long) : DiscountInput
    }

    fun validate(lineTotal: Long, discount: DiscountInput): DomainResult<Long> = when (discount) {
        is DiscountInput.Percentage ->
            DomainResult.Failure("DISCOUNT-PERCENTAGE", "الخصم النسبي غير معتمد؛ الخصم مبلغ ثابت للسطور")
        is DiscountInput.FixedAmount -> validate(lineTotal, discount.amount)
    }

    fun validate(lineTotal: Long, discount: Long): DomainResult<Long> {
        if (lineTotal < 0) return DomainResult.Failure("LINE-TOTAL-NEGATIVE", "إجمالي السطر يجب ألا يكون سالباً")
        if (discount < 0) return DomainResult.Failure("DISCOUNT-NEGATIVE", "الخصم يجب ألا يكون سالباً")
        if (discount > lineTotal) return DomainResult.Failure("DISCOUNT-EXCEEDS-LINE", "الخصم يتجاوز إجمالي السطر ولا يُقصّ")
        return DomainResult.Success(lineTotal - discount)
    }
}

object PreviousBalanceDisplay {
    fun shouldShow(balance: Long, settingEnabled: Boolean): Boolean =
        settingEnabled && balance != 0L
}

data class ProductionEntryCashInputs(
    val extraAmount: Long,
    val packingAmount: Long,
    val entryDate: String,
)

data class Acc01ProductionExpense(
    val sourceType: String,
    val amount: Long,
    val expenseDate: String,
)

object Acc01ExpectedCash {
    fun productionExpenses(entries: List<ProductionEntryCashInputs>): DomainResult<List<Acc01ProductionExpense>> {
        val invalid = entries.firstOrNull { it.extraAmount < 0 || it.packingAmount < 0 }
        if (invalid != null) return DomainResult.Failure("ACC-01-NEGATIVE", "مبالغ مصروفات الإنتاج يجب ألا تكون سالبة")
        val expenses = entries.flatMap { entry ->
            listOf(
                Acc01ProductionExpense("production_extra", entry.extraAmount, entry.entryDate),
                Acc01ProductionExpense("production_packing", entry.packingAmount, entry.entryDate),
            )
        }
        return DomainResult.Success(expenses)
    }

    fun productionExpenseTotal(entries: List<ProductionEntryCashInputs>): Long =
        entries.sumOf { it.extraAmount + it.packingAmount }
}

data class WorkerAdjustment(
    val amount: Long,
    val approvedBy: Long?,
    val status: String,
    val adjustmentDate: String,
)

data class WorkerBalanceInput(
    val workerId: String,
    val wages: Long,
    val advances: Long,
    val payments: Long,
    val adjustments: List<WorkerAdjustment>,
)

data class WorkerBalance(
    val workerId: String,
    val balance: Long,
    val dueToWorker: Long,
    val dueFromWorker: Long,
)

data class WorkerBalanceTotals(
    val dueToWorkers: Long,
    val dueFromWorkers: Long,
)

object WorkerH6 {
    fun balance(input: WorkerBalanceInput, asOf: String): DomainResult<WorkerBalance> {
        if (input.wages < 0 || input.advances < 0 || input.payments < 0) {
            return DomainResult.Failure("H6-NEGATIVE", "أجور العامل والسلف والدفعات يجب ألا تكون سالبة")
        }
        val approvedAdjustments = input.adjustments
            .filter { it.approvedBy != null && it.status == "active" && it.adjustmentDate <= asOf }
            .sumOf { it.amount }
        val net = input.wages - input.advances - input.payments + approvedAdjustments
        return DomainResult.Success(
            WorkerBalance(
                workerId = input.workerId,
                balance = net,
                dueToWorker = if (net > 0) net else 0,
                dueFromWorker = if (net < 0) -net else 0,
            )
        )
    }

    fun totals(balances: List<WorkerBalance>): WorkerBalanceTotals =
        WorkerBalanceTotals(
            dueToWorkers = balances.sumOf { it.dueToWorker },
            dueFromWorkers = balances.sumOf { it.dueFromWorker },
        )
}

data class CreateRequestResult(
    val requestId: String,
    val entityType: String,
    val entityId: String,
    val createdAt: String,
)

sealed interface T11Decision {
    data class Create(val requestId: String, val entityType: String) : T11Decision
    data class Replay(val requestId: String, val existing: CreateRequestResult) : T11Decision
}

object T11Idempotency {
    fun validateRequestId(requestId: String): DomainResult<String> =
        if (requestId.isBlank()) DomainResult.Failure("T11-REQUEST-ID", "request_id مطلوب")
        else DomainResult.Success(requestId)

    fun decide(requestId: String, entityType: String, existing: CreateRequestResult?): DomainResult<T11Decision> {
        if (requestId.isBlank()) return DomainResult.Failure("T11-REQUEST-ID", "request_id مطلوب")
        if (entityType.isBlank()) return DomainResult.Failure("T11-ENTITY-TYPE", "entity_type مطلوب")
        if (existing != null && existing.requestId != requestId) {
            return DomainResult.Failure("T11-REQUEST-MISMATCH", "نتيجة create_request_results لا تطابق request_id")
        }
        return DomainResult.Success(
            if (existing == null) T11Decision.Create(requestId, entityType)
            else T11Decision.Replay(requestId, existing)
        )
    }
}

object CreditLabel {
    const val CREDIT_SALE_LABEL = "آجل"
    fun requireCreditSaleLabel(label: String): DomainResult<String> =
        if (label == CREDIT_SALE_LABEL) DomainResult.Success(label)
        else DomainResult.Failure("CREDIT-LABEL", "تسمية البيع الآجل المعتمدة هي «آجل»")
}

fun moneyRiyal(amount: Long): String = Money.money(amount)
