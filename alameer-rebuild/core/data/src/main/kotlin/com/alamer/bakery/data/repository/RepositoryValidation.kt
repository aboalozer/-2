package com.alamer.bakery.data.repository

import com.alamer.bakery.data.json.JsonResult
import com.alamer.bakery.data.json.PureKotlinJson
import com.alamer.bakery.domain.accounting.CreditLabel
import com.alamer.bakery.domain.accounting.FixedDiscount

sealed interface RepositoryResult<out T> {
    data class Success<T>(val value: T) : RepositoryResult<T>
    data class Failure(val code: String, val message: String) : RepositoryResult<Nothing>
}

data class ValidatedSaleLine(
    val request: SaleLineRequest,
    val grossLineTotal: Long,
    val netLineTotal: Long,
)

data class ValidatedSale(
    val request: SaleRequest,
    val lines: List<ValidatedSaleLine>,
    val invoiceTotal: Long,
)

object SaleRepositoryValidation {
    fun validate(request: SaleRequest): RepositoryResult<ValidatedSale> {
        if (request.requestId.isBlank()) return RepositoryResult.Failure("T11-REQUEST-ID", "request_id مطلوب")
        if (request.lines.isEmpty()) return RepositoryResult.Failure("SALE-LINES", "يجب وجود سطر واحد على الأقل")
        request.lines.firstOrNull { it.fixedDiscount < 0 }?.let {
            return RepositoryResult.Failure("DISCOUNT-NEGATIVE", "الخصم يجب ألا يكون سالباً")
        }
        if (request.quantityIsInvalid()) return RepositoryResult.Failure("SALE-LINE", "الكمية والسعر يجب أن يكونا موجبَيْن")
        if (request.paymentMethod == "debt") {
            val label = request.creditLabel
                ?: return RepositoryResult.Failure("CREDIT-LABEL", "تسمية البيع الآجل المعتمدة هي «آجل»")
            when (val result = CreditLabel.requireCreditSaleLabel(label)) {
                is com.alamer.bakery.domain.accounting.DomainResult.Failure ->
                    return RepositoryResult.Failure(result.code, result.message)
                is com.alamer.bakery.domain.accounting.DomainResult.Success -> Unit
            }
        }
        val lines = mutableListOf<ValidatedSaleLine>()
        request.lines.forEach { line ->
            val gross = try {
                Math.multiplyExact(line.quantity, line.unitPrice)
            } catch (_: ArithmeticException) {
                return RepositoryResult.Failure("SALE-LINE", "إجمالي السطر خارج النطاق")
            }
            if (gross < 0) return RepositoryResult.Failure("SALE-LINE", "إجمالي السطر غير صالح")
            val net = when (val result = FixedDiscount.validate(gross, line.fixedDiscount)) {
                is com.alamer.bakery.domain.accounting.DomainResult.Success -> result.value
                is com.alamer.bakery.domain.accounting.DomainResult.Failure ->
                    return RepositoryResult.Failure(result.code, result.message)
            }
            lines += ValidatedSaleLine(line, gross, net)
        }
        val invoiceTotal = try {
            lines.fold(0L) { total, line -> Math.addExact(total, line.netLineTotal) }
        } catch (_: ArithmeticException) {
            return RepositoryResult.Failure("SALE-TOTAL", "إجمالي الفاتورة خارج النطاق")
        }
        return RepositoryResult.Success(ValidatedSale(request, lines, invoiceTotal))
    }

    fun auditPayload(sale: ValidatedSale): RepositoryResult<String> {
        val linesJson = sale.lines.joinToString(prefix = "[", postfix = "]") { line ->
            """{"line_no":${line.request.lineNo},"product_id":${line.request.productId},"qty":${line.request.quantity},"unit_price":${line.request.unitPrice},"gross":${line.grossLineTotal},"discount":${line.request.fixedDiscount},"net":${line.netLineTotal}}"""
        }
        val payload =
            """{"action":"insert","table":"invoices","request_id":"${escape(sale.request.requestId)}","invoice_no":"${escape(sale.request.invoiceNo)}","currency":"ريال","credit_label":"${escape(sale.request.creditLabel ?: "")}","lines":$linesJson,"total":${sale.invoiceTotal}}"""
        return when (val result = PureKotlinJson.validate(payload)) {
            is JsonResult.Success -> RepositoryResult.Success(payload)
            is JsonResult.Failure -> RepositoryResult.Failure("AUDIT-JSON", result.message)
        }
    }

    private fun SaleRequest.quantityIsInvalid(): Boolean =
        lines.any { it.quantity <= 0 || it.unitPrice <= 0 }

    private fun escape(value: String): String = buildString {
        value.forEach { c ->
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(c)
            }
        }
    }
}

object ProductionRepositoryValidation {
    fun validate(request: ProductionEntryRequest): RepositoryResult<ProductionEntryRequest> {
        if (request.requestId.isBlank()) return RepositoryResult.Failure("T11-REQUEST-ID", "request_id مطلوب")
        if (request.extraAmount < 0 || request.packingAmount < 0)
            return RepositoryResult.Failure("ACC-01-NEGATIVE", "مبالغ مصروفات الإنتاج يجب ألا تكون سالبة")
        if (request.quantity <= 0 || request.resultQuantity < 0)
            return RepositoryResult.Failure("PRODUCTION-QUANTITY", "قيم الإنتاج غير صالحة")
        return RepositoryResult.Success(request)
    }
}

object WorkerLedgerRepositoryMapping {
    fun balances(rows: List<WorkerLedgerRow>, asOf: String): RepositoryResult<List<com.alamer.bakery.domain.accounting.WorkerBalance>> {
        val balances = mutableListOf<com.alamer.bakery.domain.accounting.WorkerBalance>()
        rows.forEach { row ->
            val balance = com.alamer.bakery.domain.accounting.WorkerH6.balance(
                com.alamer.bakery.domain.accounting.WorkerBalanceInput(
                    workerId = row.workerId,
                    wages = row.wages,
                    advances = row.advances,
                    payments = row.payments,
                    adjustments = row.adjustments,
                ),
                asOf,
            )
            when (balance) {
                is com.alamer.bakery.domain.accounting.DomainResult.Success -> balances += balance.value
                is com.alamer.bakery.domain.accounting.DomainResult.Failure ->
                    return RepositoryResult.Failure(balance.code, balance.message)
            }
        }
        return RepositoryResult.Success(balances)
    }
}
