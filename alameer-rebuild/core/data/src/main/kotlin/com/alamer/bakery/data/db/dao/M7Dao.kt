package com.alamer.bakery.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.alamer.bakery.data.db.entity.AttendanceEntity
import com.alamer.bakery.data.db.entity.InvoiceLinesEntity
import com.alamer.bakery.data.db.entity.InvoicesEntity
import com.alamer.bakery.data.db.entity.SettlementDaysEntity
import com.alamer.bakery.data.db.entity.WorkerSettlementsEntity
import com.alamer.bakery.data.db.entity.WorkersEntity

@Dao
interface M7Dao {
    @Query("SELECT * FROM invoices WHERE status='active' ORDER BY invoice_date DESC,id DESC")
    fun invoices(): List<InvoicesEntity>

    @Query("SELECT * FROM invoice_lines WHERE invoice_id=:invoiceId ORDER BY line_no")
    fun invoiceLines(invoiceId: Long): List<InvoiceLinesEntity>

    @Query("SELECT * FROM workers WHERE is_active=1 ORDER BY name")
    fun workers(): List<WorkersEntity>

    @Query("SELECT * FROM attendance WHERE worker_id=:workerId AND work_date=:workDate")
    fun attendance(workerId: Long, workDate: String): AttendanceEntity?

    @Insert
    fun insertAttendance(entity: AttendanceEntity): Long

    @Update
    fun updateAttendance(entity: AttendanceEntity)

    @Query("SELECT * FROM attendance WHERE work_date=:workDate ORDER BY worker_id")
    fun attendanceForDate(workDate: String): List<AttendanceEntity>

    @Query("""SELECT a.* FROM attendance a WHERE a.worker_id=:workerId AND a.status='present'
        AND NOT EXISTS (SELECT 1 FROM settlement_days s WHERE s.worker_id=a.worker_id AND s.work_date=a.work_date)
        ORDER BY a.work_date""")
    fun unsettledPresentDays(workerId: Long): List<AttendanceEntity>

    @Query("SELECT COALESCE(SUM(amount),0) FROM worker_advances WHERE worker_id=:workerId AND status='active' AND advance_date<=:asOf")
    fun advances(workerId: Long, asOf: String): Long

    @Insert
    fun insertSettlement(entity: WorkerSettlementsEntity): Long

    @Insert
    fun insertSettlementDay(entity: SettlementDaysEntity): Long

    @Query("SELECT COALESCE(SUM(total_wages),0) FROM worker_settlements WHERE worker_id=:workerId AND status='applied'")
    fun settledWages(workerId: Long): Long
}
