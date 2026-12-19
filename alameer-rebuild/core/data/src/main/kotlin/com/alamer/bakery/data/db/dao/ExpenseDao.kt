package com.alamer.bakery.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alamer.bakery.data.db.entity.ExpensesEntity

/** مصروفات — قيد إنشاء يمر عبر T11Service لمنع التكرار. */
@Dao
interface ExpenseDao {
    @Insert
    fun insert(expense: ExpensesEntity): Long

    @Query("SELECT * FROM expenses WHERE id = :id")
    fun findById(id: Long): ExpensesEntity?

    @Query("SELECT count(*) FROM expenses")
    fun count(): Long
}
