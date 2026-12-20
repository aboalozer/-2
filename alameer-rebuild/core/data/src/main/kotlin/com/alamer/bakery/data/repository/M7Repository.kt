package com.alamer.bakery.data.repository

import com.alamer.bakery.data.db.AppDatabase
import com.alamer.bakery.data.db.T11Service
import com.alamer.bakery.data.db.entity.AttendanceEntity
import com.alamer.bakery.data.db.entity.SettlementDaysEntity
import com.alamer.bakery.data.db.entity.WorkerSettlementsEntity

data class SettlementPreview(val workerId: Long, val days: Int, val wages: Long, val advances: Long, val balance: Long)

object M7Validation {
    fun requireAttendanceStatus(status: String) =
        require(status == "present" || status == "absent" || status == "traveling") { "حالة الحضور غير صالحة" }

    fun workerSettlementBalance(advances: Long, wages: Long): Long = advances - wages
}

interface M7Repository {
    fun markAttendance(workerId: Long, workDate: String, status: String, createdBy: Long)
    fun settlementPreview(workerId: Long, asOf: String): SettlementPreview
    fun confirmSettlement(workerId: Long, asOf: String, createdBy: Long): T11Service.CreateResult
}

class RoomM7Repository(private val db: AppDatabase) : M7Repository {
    private val dao get() = db.m7Dao()
    private val now get() = T11Service.nowLocal()

    override fun markAttendance(workerId: Long, workDate: String, status: String, createdBy: Long) {
        M7Validation.requireAttendanceStatus(status)
        val existing = dao.attendance(workerId, workDate)
        if (existing == null) {
            dao.insertAttendance(AttendanceEntity(0, workerId, workDate, status, createdBy, now, createdBy, now))
        } else {
            dao.updateAttendance(existing.copy(status = status, changed_by = createdBy, changed_at = now))
        }
    }

    override fun settlementPreview(workerId: Long, asOf: String): SettlementPreview {
        val worker = dao.workers().firstOrNull { it.id == workerId } ?: error("العامل غير موجود")
        val days = dao.unsettledPresentDays(workerId).filter { it.work_date <= asOf }
        val wages = days.size.toLong() * worker.daily_wage
        val advances = dao.advances(workerId, asOf)
        return SettlementPreview(workerId, days.size, wages, advances, M7Validation.workerSettlementBalance(advances, wages))
    }

    override fun confirmSettlement(workerId: Long, asOf: String, createdBy: Long): T11Service.CreateResult {
        val preview = settlementPreview(workerId, asOf)
        require(preview.days > 0) { "لا توجد أيام حضور غير موصلة" }
        val worker = dao.workers().firstOrNull { it.id == workerId }!!
        val requestId = "settlement-$workerId-$asOf-${java.util.UUID.randomUUID()}"
        return T11Service(db).create("worker_settlements", requestId) {
            val settlementId = dao.insertSettlement(
                WorkerSettlementsEntity(
                    worker_id = workerId,
                    settlement_date = asOf,
                    total_wages = preview.wages,
                    total_applied = preview.advances,
                    balance_after = preview.balance,
                    status = "applied",
                    note = null,
                    created_by = createdBy,
                    created_at = now,
                    approved_by = createdBy,
                    updated_at = null,
                    source_type = "manual",
                    source_id = null,
                    line_no = 0,
                    request_id = requestId,
                )
            )
            dao.unsettledPresentDays(workerId).filter { it.work_date <= asOf }.forEach {
                dao.insertSettlementDay(SettlementDaysEntity(0, settlementId, workerId, it.work_date, worker.daily_wage, createdBy, null, now))
            }
            settlementId
        }
    }
}
