package com.alamer.bakery.data.repository

import com.alamer.bakery.data.db.entity.ShopSettingsEntity

interface ShopSettingsRepository {
    fun get(key: String): String?
    fun put(key: String, value: String, updatedBy: Long?, updatedAt: String)
}

data class SaleLineRequest(
    val lineNo: Int,
    val productId: Long,
    val quantity: Long,
    val unitPrice: Long,
    val fixedDiscount: Long,
)

data class SaleRequest(
    val requestId: String,
    val invoiceNo: String,
    val invoiceType: String,
    val paymentMethod: String,
    val creditLabel: String?,
    val customerId: Long,
    val invoiceDate: String,
    val createdBy: Long,
    val createdAt: String,
    val paid: Long,
    val creditUsed: Long,
    val lines: List<SaleLineRequest>,
)

data class SaleResult(
    val entityId: Long,
    val replayed: Boolean,
)

interface SaleRepository {
    fun create(request: SaleRequest): SaleResult
}

data class ProductionEntryRequest(
    val requestId: String,
    val workerId: Long,
    val productId: Long,
    val entryDate: String,
    val quantity: Long,
    val unitId: Long,
    val conversionRuleId: Long?,
    val factorNum: Long?,
    val factorDen: Long?,
    val resultQuantity: Long,
    val flourBags: Long,
    val extraAmount: Long,
    val packingAmount: Long,
    val note: String?,
    val createdBy: Long,
    val createdAt: String,
)

data class ProductionEntryResult(val entityId: Long, val replayed: Boolean)

interface ProductionRepository {
    fun create(request: ProductionEntryRequest): ProductionEntryResult
}

data class WorkerLedgerRow(
    val workerId: String,
    val wages: Long,
    val advances: Long,
    val payments: Long,
    val adjustments: List<com.alamer.bakery.domain.accounting.WorkerAdjustment>,
)

interface WorkerLedgerRepository {
    fun ledger(asOf: String): List<com.alamer.bakery.domain.accounting.WorkerBalance>
}
