package com.alamer.bakery.data.repository

import com.alamer.bakery.data.db.AppDatabase
import com.alamer.bakery.data.db.T11Service
import com.alamer.bakery.data.db.entity.AuditEventsEntity
import com.alamer.bakery.data.db.entity.ExpensesEntity
import com.alamer.bakery.data.db.entity.InvoiceLinesEntity
import com.alamer.bakery.data.db.entity.InvoicesEntity
import com.alamer.bakery.data.db.entity.ProductionEntriesEntity
import com.alamer.bakery.data.db.entity.ShopSettingsEntity
import com.alamer.bakery.domain.accounting.WorkerAdjustment

class RoomShopSettingsRepository(private val db: AppDatabase) : ShopSettingsRepository {
    override fun get(key: String): String? = db.shopSettingsDao().get(key)

    override fun put(key: String, value: String, updatedBy: Long?, updatedAt: String) {
        db.shopSettingsDao().upsert(ShopSettingsEntity(key, value, updatedAt, updatedBy))
    }
}

class RoomSaleRepository(private val db: AppDatabase) : SaleRepository {
    override fun create(request: SaleRequest): SaleResult {
        val validated = SaleRepositoryValidation.validate(request)
        if (validated is RepositoryResult.Failure) throw RepositoryException(validated.code, validated.message)
        val sale = (validated as RepositoryResult.Success).value
        val audit = SaleRepositoryValidation.auditPayload(sale)
        if (audit is RepositoryResult.Failure) throw RepositoryException(audit.code, audit.message)
        val auditPayload = (audit as RepositoryResult.Success).value

        val result = T11Service(db).create("invoices", request.requestId) {
            val debtAdded = if (request.paymentMethod == "partial") sale.invoiceTotal - request.paid else if (request.paymentMethod == "debt") sale.invoiceTotal else 0
            val invoiceId = db.invoiceDao().insertInvoice(
                InvoicesEntity(
                    invoice_no = request.invoiceNo,
                    invoice_type = request.invoiceType,
                    payment_method = request.paymentMethod,
                    customer_id = request.customerId,
                    invoice_date = request.invoiceDate,
                    total = sale.invoiceTotal,
                    paid = request.paid,
                    credit_used = request.creditUsed,
                    debt_added = debtAdded,
                    status = "active",
                    edit_open = 0,
                    created_by = request.createdBy,
                    created_at = request.createdAt,
                    request_id = request.requestId,
                )
            )
            sale.lines.forEach { line ->
                db.invoiceDao().insertLine(
                    InvoiceLinesEntity(
                        invoice_id = invoiceId,
                        line_no = line.request.lineNo.toLong(),
                        product_id = line.request.productId,
                        qty = line.request.quantity,
                        unit_price = line.request.unitPrice,
                        line_total = line.netLineTotal,
                        created_at = request.createdAt,
                        created_by = request.createdBy,
                    )
                )
            }
            db.auditDao().insert(
                AuditEventsEntity(
                    event_time = request.createdAt,
                    user_id = request.createdBy,
                    action = "insert",
                    table_name = "invoices",
                    record_id = invoiceId,
                    before_json = null,
                    after_json = auditPayload,
                )
            )
            invoiceId
        }
        return SaleResult(result.entityId, result.replayed)
    }
}

class RoomProductionRepository(private val db: AppDatabase) : ProductionRepository {
    override fun create(request: ProductionEntryRequest): ProductionEntryResult {
        val validated = ProductionRepositoryValidation.validate(request)
        if (validated is RepositoryResult.Failure) throw RepositoryException(validated.code, validated.message)

        val result = T11Service(db).create("production_entries", request.requestId) {
            val productionId = db.productionDao().insert(
                ProductionEntriesEntity(
                    worker_id = request.workerId,
                    product_id = request.productId,
                    entry_date = request.entryDate,
                    qty = request.quantity,
                    unit_id = request.unitId,
                    conversion_rule_id = request.conversionRuleId,
                    factor_num = request.factorNum,
                    factor_den = request.factorDen,
                    result_qty = request.resultQuantity,
                    flour_bags = request.flourBags,
                    extra_amount = request.extraAmount,
                    packing_amount = request.packingAmount,
                    note = request.note,
                    created_by = request.createdBy,
                    created_at = request.createdAt,
                    status = "active",
                    source_type = "manual",
                    line_no = 0,
                    request_id = request.requestId,
                )
            )
            if (request.extraAmount != 0L) insertMirrorExpense(
                request, productionId, "production_extra", "إضافي الإنتاج", request.extraAmount, 0
            )
            if (request.packingAmount != 0L) insertMirrorExpense(
                request, productionId, "production_packing", "تكيس الإنتاج", request.packingAmount, 1
            )
            productionId
        }
        return ProductionEntryResult(result.entityId, result.replayed)
    }

    private fun insertMirrorExpense(
        request: ProductionEntryRequest,
        sourceId: Long,
        sourceType: String,
        name: String,
        amount: Long,
        lineNo: Int,
    ) {
        db.expenseDao().insert(
            ExpensesEntity(
                expense_date = request.entryDate,
                name = name,
                amount = amount,
                status = "active",
                source_type = sourceType,
                source_id = sourceId,
                line_no = lineNo.toLong(),
                note = "مرآة تلقائية لسجل الإنتاج",
                created_by = request.createdBy,
                created_at = request.createdAt,
            )
        )
    }
}

class RoomWorkerLedgerRepository(private val db: AppDatabase) : WorkerLedgerRepository {
    override fun ledger(asOf: String): List<com.alamer.bakery.domain.accounting.WorkerBalance> {
        val wages = db.workerLedgerDao().wages(asOf).associate { it.worker_id to it.wages }
        val advances = db.workerLedgerDao().advances(asOf).associate { it.worker_id to it.amount }
        val payments = db.workerLedgerDao().payments(asOf).associate { it.worker_id to it.amount }
        val adjustments = db.workerLedgerDao().adjustments(asOf).groupBy { it.worker_id }
        val workerIds = (wages.keys + advances.keys + payments.keys + adjustments.keys).sorted()
        val rows = workerIds.map { id ->
            WorkerLedgerRow(
                workerId = id.toString(),
                wages = wages[id] ?: 0,
                advances = advances[id] ?: 0,
                payments = payments[id] ?: 0,
                adjustments = (adjustments[id] ?: emptyList()).map {
                    WorkerAdjustment(it.amount, it.approved_by, it.status, it.adjustment_date)
                },
            )
        }
        val result = WorkerLedgerRepositoryMapping.balances(rows, asOf)
        if (result is RepositoryResult.Failure) throw RepositoryException(result.code, result.message)
        return (result as RepositoryResult.Success).value
    }
}

class RepositoryException(val code: String, override val message: String) : IllegalArgumentException("$code: $message")
