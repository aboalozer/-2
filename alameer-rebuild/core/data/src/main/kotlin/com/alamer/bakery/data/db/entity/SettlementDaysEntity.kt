package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `settlement_days` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "settlement_days",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["created_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = WorkersEntity::class, parentColumns = ["id"], childColumns = ["worker_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = WorkerSettlementsEntity::class, parentColumns = ["id"], childColumns = ["settlement_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["created_by"], unique = false, name = "ix_settlement_days_created_by"),
        Index(value = ["worker_id"], unique = false, name = "ix_settlement_days_worker_id"),
        Index(value = ["settlement_id"], unique = false, name = "ix_settlement_days_settlement_id"),
        Index(value = ["worker_id", "work_date"], unique = true, name = "ux_settlement_days_worker_work_date"),
    ],
)
data class SettlementDaysEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "settlement_id")
    val settlement_id: Long,
    @ColumnInfo(name = "worker_id")
    val worker_id: Long,
    @ColumnInfo(name = "work_date")
    val work_date: String,
    @ColumnInfo(name = "wage_amount")
    val wage_amount: Long,
    @ColumnInfo(name = "created_by")
    val created_by: Long? = null,
    @ColumnInfo(name = "updated_at")
    val updated_at: String? = null,
    @ColumnInfo(name = "created_at", defaultValue = "(datetime('now','localtime'))")
    val created_at: String,
)