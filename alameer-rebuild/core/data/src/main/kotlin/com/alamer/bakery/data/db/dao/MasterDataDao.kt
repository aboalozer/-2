package com.alamer.bakery.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.alamer.bakery.data.db.entity.CategoriesEntity
import com.alamer.bakery.data.db.entity.CustomersEntity
import com.alamer.bakery.data.db.entity.ExpensesEntity
import com.alamer.bakery.data.db.entity.PaymentsEntity
import com.alamer.bakery.data.db.entity.ProductsEntity
import com.alamer.bakery.data.db.entity.UnitsEntity
import com.alamer.bakery.data.db.entity.WorkerAdvancesEntity
import com.alamer.bakery.data.db.entity.WorkerPaymentsEntity
import com.alamer.bakery.data.db.entity.WorkersEntity

@Dao
interface MasterDataDao {
    @Query("SELECT * FROM categories ORDER BY sort_order, name")
    fun categories(): List<CategoriesEntity>

    @Insert fun insertCategory(entity: CategoriesEntity): Long
    @Update fun updateCategory(entity: CategoriesEntity)

    @Query("SELECT * FROM units WHERE is_active=1 ORDER BY name")
    fun units(): List<UnitsEntity>

    @Insert fun insertUnit(entity: UnitsEntity): Long

    @Query("SELECT * FROM products ORDER BY name")
    fun products(): List<ProductsEntity>

    @Insert fun insertProduct(entity: ProductsEntity): Long
    @Update fun updateProduct(entity: ProductsEntity)

    @Query("SELECT * FROM customers WHERE name LIKE '%' || :query || '%' OR :query='' ORDER BY name")
    fun customers(query: String): List<CustomersEntity>

    @Insert fun insertCustomer(entity: CustomersEntity): Long
    @Update fun updateCustomer(entity: CustomersEntity)

    @Query("SELECT * FROM workers ORDER BY name")
    fun workers(): List<WorkersEntity>

    @Insert fun insertWorker(entity: WorkersEntity): Long
    @Update fun updateWorker(entity: WorkersEntity)

    @Insert fun insertPayment(entity: PaymentsEntity): Long
    @Query("SELECT * FROM payments WHERE customer_id=:customerId ORDER BY pay_date DESC,id DESC")
    fun payments(customerId: Long): List<PaymentsEntity>

    @Insert fun insertExpense(entity: ExpensesEntity): Long
    @Query("SELECT * FROM expenses WHERE status='active' ORDER BY expense_date DESC,id DESC")
    fun expenses(): List<ExpensesEntity>

    @Query("SELECT * FROM expenses WHERE status='active' ORDER BY expense_date DESC,id DESC LIMIT :limit OFFSET :offset")
    fun expensesPage(limit: Int, offset: Int): List<ExpensesEntity>

    @Insert fun insertWorkerAdvance(entity: WorkerAdvancesEntity): Long
    @Insert fun insertWorkerPayment(entity: WorkerPaymentsEntity): Long
}
