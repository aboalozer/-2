package com.alamer.bakery.data.repository

import com.alamer.bakery.data.db.AppDatabase
import com.alamer.bakery.data.db.T11Service
import com.alamer.bakery.data.db.entity.BranchesEntity
import com.alamer.bakery.data.db.entity.InventoryMovementsEntity
import com.alamer.bakery.data.db.entity.StocktakeLinesEntity
import com.alamer.bakery.data.db.entity.StocktakesEntity
import com.alamer.bakery.data.db.entity.TransferHeadersEntity
import com.alamer.bakery.data.db.entity.TransferLinesEntity
import com.alamer.bakery.data.db.entity.WasteEntity

data class BranchRequest(val id: Long = 0, val name: String, val active: Boolean)
data class TransferLineRequest(val productId: Long, val quantity: Long)
data class TransferRequest(val requestId: String, val branchId: Long, val lines: List<TransferLineRequest>, val note: String?, val createdBy: Long)
data class WasteRequest(val requestId: String, val productId: Long, val locationType: String, val branchId: Long?, val quantity: Long, val reason: String?, val createdBy: Long)
data class StocktakeLineRequest(val productId: Long, val computedQty: Long, val actualQty: Long, val note: String?)
data class StocktakeRequest(val requestId: String, val locationType: String, val branchId: Long?, val lines: List<StocktakeLineRequest>, val createdBy: Long)

object M6Validation {
    fun requireName(value: String) = require(value.trim().isNotBlank()) { "الاسم مطلوب" }
    fun requirePositiveQuantity(value: Long) = require(value > 0) { "الكمية يجب أن تكون موجبة" }
    fun requireNonNegativeQuantity(value: Long) = require(value >= 0) { "الكمية يجب ألا تكون سالبة" }
    fun requireLinesNotEmpty(lines: Collection<*>) = require(lines.isNotEmpty()) { "يجب إضافة سطر واحد على الأقل" }
    fun requireDraftStatus(status: String) = require(status == "draft") { "الجرد المعتمد أو المغلق لا يمكن تعديله" }
}

interface M6Repository {
    fun branches(): List<BranchesEntity>
    fun saveBranch(request: BranchRequest): Long
    fun transfers(): List<TransferHeadersEntity>
    fun createTransfer(request: TransferRequest): T11Service.CreateResult
    fun waste(): List<WasteEntity>
    fun createWaste(request: WasteRequest): T11Service.CreateResult
    fun stocktakes(): List<StocktakesEntity>
    fun stocktakeLines(stocktakeId: Long): List<StocktakeLinesEntity>
    fun createStocktake(request: StocktakeRequest): T11Service.CreateResult
    fun approveStocktake(stocktakeId: Long, approvedBy: Long)
}

class RoomM6Repository(private val db: AppDatabase) : M6Repository {
    private val dao get() = db.m6Dao()
    private val now get() = T11Service.nowLocal()
    private val today get() = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ISO_DATE)

    override fun branches() = dao.branches()
    override fun saveBranch(request: BranchRequest): Long {
        M6Validation.requireName(request.name)
        val entity = BranchesEntity(request.id, request.name.trim(), if (request.active) 1 else 0, now, null)
        return if (request.id == 0L) dao.insertBranch(entity) else {
            dao.updateBranch(entity)
            request.id
        }
    }

    override fun transfers() = dao.transfers()
    override fun createTransfer(request: TransferRequest): T11Service.CreateResult {
        M6Validation.requireLinesNotEmpty(request.lines)
        request.lines.forEach { M6Validation.requirePositiveQuantity(it.quantity) }
        return T11Service(db).create("transfer_headers", request.requestId) {
            val headerId = dao.insertTransferHeader(
                TransferHeadersEntity(0, null, "main", request.branchId, today, "completed", request.note, request.createdBy, now, now, null, request.requestId)
            )
            request.lines.forEachIndexed { index, line ->
                val lineNo = index + 1L
                dao.insertTransferLine(TransferLinesEntity(0, headerId, lineNo, line.productId, line.quantity, request.createdBy, null, now))
                dao.insertMovement(InventoryMovementsEntity(0, line.productId, "main", null, "transfer_out", -line.quantity, "transfer", headerId, lineNo, "تحويل صادر", request.createdBy, now, today, "active", null, "${request.requestId}-out-${lineNo}"))
                dao.insertMovement(InventoryMovementsEntity(0, line.productId, "branch", request.branchId, "transfer_in", line.quantity, "transfer", headerId, lineNo, "تحويل وارد", request.createdBy, now, today, "active", null, "${request.requestId}-in-${lineNo}"))
            }
            headerId
        }
    }

    override fun waste() = dao.waste()
    override fun createWaste(request: WasteRequest): T11Service.CreateResult {
        M6Validation.requirePositiveQuantity(request.quantity)
        require(request.locationType == "main" || request.locationType == "branch") { "موقع المخزون غير صالح" }
        if (request.locationType == "main") require(request.branchId == null) { "المخزن الرئيسي لا يرتبط بفرع" }
        if (request.locationType == "branch") require(request.branchId != null) { "يجب اختيار الفرع" }
        return T11Service(db).create("waste", request.requestId) {
            val wasteId = dao.insertWaste(WasteEntity(0, request.productId, request.locationType, request.branchId, request.quantity, "main", null, today, request.reason, request.createdBy, now, "active", null, "manual", null, 0, request.requestId))
            dao.insertMovement(InventoryMovementsEntity(0, request.productId, request.locationType, request.branchId, "waste", -request.quantity, "waste", wasteId, 0, request.reason, request.createdBy, now, today, "active", null, "${request.requestId}-movement"))
            wasteId
        }
    }

    override fun stocktakes() = dao.stocktakes()
    override fun stocktakeLines(stocktakeId: Long) = dao.stocktakeLines(stocktakeId)
    override fun createStocktake(request: StocktakeRequest): T11Service.CreateResult {
        M6Validation.requireLinesNotEmpty(request.lines)
        request.lines.forEach {
            M6Validation.requireNonNegativeQuantity(it.computedQty)
            M6Validation.requireNonNegativeQuantity(it.actualQty)
        }
        require(request.locationType == "main" || request.locationType == "branch") { "موقع الجرد غير صالح" }
        if (request.locationType == "main") require(request.branchId == null) { "المخزن الرئيسي لا يرتبط بفرع" }
        if (request.locationType == "branch") require(request.branchId != null) { "يجب اختيار الفرع" }
        return T11Service(db).create("stocktakes", request.requestId) {
            val stocktakeId = dao.insertStocktake(StocktakesEntity(0, request.locationType, request.branchId, today, "draft", null, null, request.createdBy, now, null, request.requestId))
            request.lines.forEach {
                dao.insertStocktakeLine(StocktakeLinesEntity(0, stocktakeId, it.productId, it.computedQty, it.actualQty, it.computedQty - it.actualQty, it.note, request.createdBy, null, now))
            }
            stocktakeId
        }
    }

    override fun approveStocktake(stocktakeId: Long, approvedBy: Long) {
        val stocktake = dao.stocktakes().firstOrNull { it.id == stocktakeId } ?: error("الجرد غير موجود")
        M6Validation.requireDraftStatus(stocktake.status)
        dao.updateStocktake(stocktake.copy(status = "approved", approved_by = approvedBy, approved_at = now, updated_at = now))
    }
}
