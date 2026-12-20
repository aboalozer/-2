package com.alamer.bakery.data.repository

import com.alamer.bakery.data.db.entity.CategoriesEntity
import com.alamer.bakery.data.db.entity.CustomersEntity
import com.alamer.bakery.data.db.entity.ExpensesEntity
import com.alamer.bakery.data.db.entity.PaymentsEntity
import com.alamer.bakery.data.db.entity.ProductsEntity
import com.alamer.bakery.data.db.entity.WorkerAdvancesEntity
import com.alamer.bakery.data.db.entity.WorkerPaymentsEntity
import com.alamer.bakery.data.db.entity.WorkersEntity

data class MasterCategoryRequest(val id: Long = 0, val name: String, val color: String?, val active: Boolean)
data class MasterProductRequest(val id: Long = 0, val name: String, val categoryId: Long?, val unitId: Long, val wholesale: Long, val retail: Long, val color: String?, val active: Boolean)
data class MasterCustomerRequest(val id: Long = 0, val name: String, val phone: String?, val note: String?, val active: Boolean)
data class MasterWorkerRequest(val id: Long = 0, val name: String, val dailyWage: Long, val active: Boolean)
data class PaymentReceiptRequest(val requestId: String, val receiptNo: String?, val customerId: Long, val amount: Long, val date: String, val note: String?, val createdBy: Long)
data class ManualExpenseRequest(val requestId: String, val date: String, val name: String, val amount: Long, val note: String?, val createdBy: Long)
data class WorkerCashRequest(val requestId: String, val workerId: Long, val amount: Long, val date: String, val note: String?, val createdBy: Long)

interface MasterDataRepository {
    fun categories(): List<CategoriesEntity>
    fun saveCategory(request: MasterCategoryRequest): Long
    fun products(): List<ProductsEntity>
    fun saveProduct(request: MasterProductRequest): Long
    fun units(): List<com.alamer.bakery.data.db.entity.UnitsEntity>
    fun ensureUnit(name: String): Long
    fun customers(query: String = ""): List<CustomersEntity>
    fun saveCustomer(request: MasterCustomerRequest): Long
    fun workers(): List<WorkersEntity>
    fun saveWorker(request: MasterWorkerRequest): Long
    fun payments(customerId: Long): List<PaymentsEntity>
    fun createPayment(request: PaymentReceiptRequest): com.alamer.bakery.data.db.T11Service.CreateResult
    fun expenses(): List<ExpensesEntity>
    fun expensesPage(limit: Int, offset: Int): List<ExpensesEntity>
    fun createExpense(request: ManualExpenseRequest): com.alamer.bakery.data.db.T11Service.CreateResult
    fun createWorkerAdvance(request: WorkerCashRequest): com.alamer.bakery.data.db.T11Service.CreateResult
    fun createWorkerPayment(request: WorkerCashRequest): com.alamer.bakery.data.db.T11Service.CreateResult
}
