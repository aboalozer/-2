package com.alamer.bakery.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.alamer.bakery.data.db.entity.PaymentsEntity

/**
 * إيصالات التسديد — **لا يُحتوي على أي عملية حذف** (قاعدة F2/C04:
 * الإيصال لا يُحذف إطلاقاً؛ الحماية مطبقة أيضاً بمشغّل trg_no_del_payments على مستوى القاعدة).
 */
@Dao
interface PaymentDao {
    @Insert
    fun insert(payment: PaymentsEntity): Long

    @Query("SELECT * FROM payments WHERE id = :id")
    fun findById(id: Long): PaymentsEntity?

    @Query("SELECT * FROM payments WHERE customer_id = :customerId ORDER BY pay_date, id")
    fun listByCustomer(customerId: Long): List<PaymentsEntity>

    @Query("SELECT count(*) FROM payments")
    fun count(): Long
}
