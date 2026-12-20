package com.alamer.bakery.data.repository

import com.alamer.bakery.data.db.AppDatabase
import com.alamer.bakery.data.db.T11Service
import com.alamer.bakery.data.db.entity.AuditEventsEntity
import com.alamer.bakery.data.db.entity.CategoriesEntity
import com.alamer.bakery.data.db.entity.CustomersEntity
import com.alamer.bakery.data.db.entity.ExpensesEntity
import com.alamer.bakery.data.db.entity.InvoiceLinesEntity
import com.alamer.bakery.data.db.entity.InvoicesEntity
import com.alamer.bakery.data.db.entity.PaymentsEntity
import com.alamer.bakery.data.db.entity.ProductionEntriesEntity
import com.alamer.bakery.data.db.entity.ProductsEntity
import com.alamer.bakery.data.db.entity.ShopSettingsEntity
import com.alamer.bakery.data.db.entity.WorkerAdvancesEntity
import com.alamer.bakery.data.db.entity.WorkerPaymentsEntity
import com.alamer.bakery.data.db.entity.WorkersEntity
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
        val balances = (result as RepositoryResult.Success).value
        val names = db.masterDataDao().workers().associate { it.id to it.name }
        return balances.map { balance ->
            balance.copy(workerId = names[balance.workerId.toLongOrNull()] ?: balance.workerId)
        }
    }
}

object MasterDataValidation {
    fun requireName(value: String): String {
        require(value.isNotBlank()) { "الاسم مطلوب" }
        return value.trim()
    }
    fun requireNonNegative(value: Long, field: String) {
        require(value >= 0) { "$field يجب ألا يكون سالباً" }
    }
    fun requirePositive(value: Long, field: String) {
        require(value > 0) { "$field يجب أن يكون موجباً" }
    }
    fun requireHexColor(value: String?) {
        if (value.isNullOrBlank()) return
        require(Regex("^#[0-9A-Fa-f]{6}$").matches(value)) { "لون المنتج يجب أن يكون بصيغة HEX مثل #205B44" }
    }
    fun requireHexColorOrNull(value: String?): String? {
        if (value.isNullOrBlank()) return null
        requireHexColor(value)
        return value
    }
}

class RoomMasterDataRepository(private val db: AppDatabase) : MasterDataRepository {
    private val dao get() = db.masterDataDao()
    private val now get() = com.alamer.bakery.data.db.T11Service.nowLocal()

    override fun categories() = dao.categories()
    override fun saveCategory(request: MasterCategoryRequest): Long {
        MasterDataValidation.requireName(request.name)
        val entity = CategoriesEntity(request.id, request.name.trim(), request.color, 0, if (request.active) 1 else 0, now, null)
        return if (request.id == 0L) dao.insertCategory(entity) else { dao.updateCategory(entity.copy(color = request.color)); request.id }
    }
    override fun products() = dao.products()
    override fun saveProduct(request: MasterProductRequest): Long {
        MasterDataValidation.requireName(request.name)
        MasterDataValidation.requireNonNegative(request.wholesale, "سعر الجملة")
        MasterDataValidation.requireNonNegative(request.retail, "سعر البيع")
        MasterDataValidation.requireHexColor(request.color)
        val entity = ProductsEntity(request.id, null, request.name.trim(), request.categoryId, request.unitId, request.wholesale, request.retail, null, request.color, if (request.active) 1 else 0, now, null)
        return if (request.id == 0L) dao.insertProduct(entity) else { dao.updateProduct(entity); request.id }
    }
    override fun units() = dao.units()
    override fun ensureUnit(name: String): Long {
        dao.units().firstOrNull { it.name == name }?.let { return it.id }
        return dao.insertUnit(com.alamer.bakery.data.db.entity.UnitsEntity(name = name.trim(), is_active = 1, created_at = now))
    }
    override fun customers(query: String) = dao.customers(query.trim())
    override fun saveCustomer(request: MasterCustomerRequest): Long {
        MasterDataValidation.requireName(request.name)
        val entity = CustomersEntity(request.id, request.name.trim(), request.phone, request.note, if (request.active) 1 else 0, now, null)
        return if (request.id == 0L) dao.insertCustomer(entity) else { dao.updateCustomer(entity); request.id }
    }
    override fun workers() = dao.workers()
    override fun saveWorker(request: MasterWorkerRequest): Long {
        MasterDataValidation.requireName(request.name)
        MasterDataValidation.requireNonNegative(request.dailyWage, "الأجر اليومي")
        val entity = WorkersEntity(request.id, request.name.trim(), request.dailyWage, null, if (request.active) 1 else 0, now, null)
        return if (request.id == 0L) dao.insertWorker(entity) else { dao.updateWorker(entity); request.id }
    }
    override fun payments(customerId: Long) = dao.payments(customerId)
    override fun createPayment(request: PaymentReceiptRequest): com.alamer.bakery.data.db.T11Service.CreateResult {
        MasterDataValidation.requirePositive(request.amount, "المبلغ")
        return com.alamer.bakery.data.db.T11Service(db).create("payments", request.requestId) {
            dao.insertPayment(PaymentsEntity(receipt_no = request.receiptNo, customer_id = request.customerId, invoice_id = null, amount = request.amount, pay_date = request.date, note = request.note, created_by = request.createdBy, created_at = now, updated_at = null, status = "active", source_type = "manual", source_id = null, line_no = 0, request_id = request.requestId))
        }
    }
    override fun expenses() = dao.expenses()
    override fun expensesPage(limit: Int, offset: Int) = dao.expensesPage(limit, offset)
    override fun createExpense(request: ManualExpenseRequest): com.alamer.bakery.data.db.T11Service.CreateResult {
        MasterDataValidation.requireName(request.name)
        MasterDataValidation.requirePositive(request.amount, "المبلغ")
        return com.alamer.bakery.data.db.T11Service(db).create("expenses", request.requestId) {
            dao.insertExpense(ExpensesEntity(expense_date = request.date, name = request.name.trim(), amount = request.amount, status = "active", source_type = "manual", source_id = null, line_no = 0, note = request.note, created_by = request.createdBy, created_at = now, voided_at = null, void_reason = null, updated_at = null, request_id = request.requestId))
        }
    }
    override fun createWorkerAdvance(request: WorkerCashRequest): com.alamer.bakery.data.db.T11Service.CreateResult {
        MasterDataValidation.requirePositive(request.amount, "المبلغ")
        return com.alamer.bakery.data.db.T11Service(db).create("worker_advances", request.requestId) {
            val advanceId = dao.insertWorkerAdvance(WorkerAdvancesEntity(worker_id = request.workerId, amount = request.amount, advance_date = request.date, note = request.note, created_by = request.createdBy, created_at = now, status = "active", updated_at = null, source_type = "manual", source_id = null, line_no = 0, request_id = request.requestId))
            val mirrorId = "mirror-" + request.requestId
            val workerName = dao.workers().firstOrNull { it.id == request.workerId }?.name
            val expenseId = dao.insertExpense(ExpensesEntity(expense_date = request.date, name = listOfNotNull("سلفة عامل", workerName).joinToString(" — "), amount = request.amount, status = "active", source_type = "worker_advance", source_id = advanceId, line_no = 0, note = request.note, created_by = request.createdBy, created_at = now, voided_at = null, void_reason = null, updated_at = null, request_id = mirrorId))
            db.createRequestDao().insert(com.alamer.bakery.data.db.entity.CreateRequestResultsEntity(mirrorId, "expenses", expenseId.toString(), now))
            advanceId
        }
    }
    override fun createWorkerPayment(request: WorkerCashRequest): com.alamer.bakery.data.db.T11Service.CreateResult {
        MasterDataValidation.requirePositive(request.amount, "المبلغ")
        return com.alamer.bakery.data.db.T11Service(db).create("worker_payments", request.requestId) {
            val paymentId = dao.insertWorkerPayment(WorkerPaymentsEntity(worker_id = request.workerId, amount = request.amount, pay_date = request.date, note = request.note, created_by = request.createdBy, created_at = now, status = "active", updated_at = null, source_type = "manual", source_id = null, line_no = 0, request_id = request.requestId))
            val mirrorId = "mirror-" + request.requestId
            val workerName = dao.workers().firstOrNull { it.id == request.workerId }?.name
            val expenseId = dao.insertExpense(ExpensesEntity(expense_date = request.date, name = listOfNotNull("دفعة عامل", workerName).joinToString(" — "), amount = request.amount, status = "active", source_type = "worker_payment", source_id = paymentId, line_no = 0, note = request.note, created_by = request.createdBy, created_at = now, voided_at = null, void_reason = null, updated_at = null, request_id = mirrorId))
            db.createRequestDao().insert(com.alamer.bakery.data.db.entity.CreateRequestResultsEntity(mirrorId, "expenses", expenseId.toString(), now))
            paymentId
        }
    }
}

class RepositoryException(val code: String, override val message: String) : IllegalArgumentException("$code: $message")
