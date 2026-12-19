package com.alamer.bakery.data.db.dao

import androidx.room.Dao
import androidx.room.Query

@Dao
interface CustomerBalanceDao {
    @Query(
        "SELECT COALESCE(SUM(CASE WHEN direction = 'debit' THEN amount ELSE 0 END),0) - " +
            "COALESCE(SUM(CASE WHEN direction = 'credit' THEN amount ELSE 0 END),0) " +
            "FROM customer_transactions WHERE customer_id = :customerId AND status = 'active'"
    )
    fun balance(customerId: Long): Long
}
