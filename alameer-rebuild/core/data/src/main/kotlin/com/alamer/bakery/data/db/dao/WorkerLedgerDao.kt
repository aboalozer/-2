package com.alamer.bakery.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.ColumnInfo
import com.alamer.bakery.data.db.entity.WorkerAdjustmentsEntity

data class WorkerWagesRow(
    @ColumnInfo(name = "worker_id") val worker_id: Long,
    @ColumnInfo(name = "wages") val wages: Long,
)

data class WorkerAmountRow(
    @ColumnInfo(name = "worker_id") val worker_id: Long,
    @ColumnInfo(name = "amount") val amount: Long,
)

@Dao
interface WorkerLedgerDao {
    @Query("SELECT worker_id, COALESCE(SUM(total_wages), 0) AS wages FROM worker_settlements WHERE status = 'applied' AND settlement_date <= :asOf GROUP BY worker_id")
    fun wages(asOf: String): List<WorkerWagesRow>

    @Query("SELECT worker_id, COALESCE(SUM(amount), 0) AS amount FROM worker_advances WHERE status = 'active' AND advance_date <= :asOf GROUP BY worker_id")
    fun advances(asOf: String): List<WorkerAmountRow>

    @Query("SELECT worker_id, COALESCE(SUM(amount), 0) AS amount FROM worker_payments WHERE status = 'active' AND pay_date <= :asOf GROUP BY worker_id")
    fun payments(asOf: String): List<WorkerAmountRow>

    @Query("SELECT * FROM worker_adjustments WHERE adjustment_date <= :asOf")
    fun adjustments(asOf: String): List<WorkerAdjustmentsEntity>
}
