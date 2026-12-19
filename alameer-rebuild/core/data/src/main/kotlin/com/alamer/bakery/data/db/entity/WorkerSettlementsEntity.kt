package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `worker_settlements` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "worker_settlements",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["approved_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["created_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = WorkersEntity::class, parentColumns = ["id"], childColumns = ["worker_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["source_type", "source_id", "line_no"], unique = true, name = "ux_worker_settlements_source"),
        Index(value = ["approved_by"], unique = false, name = "ix_worker_settlements_approved_by"),
        Index(value = ["created_by"], unique = false, name = "ix_worker_settlements_created_by"),
        Index(value = ["worker_id"], unique = false, name = "ix_worker_settlements_worker_id"),
    ],
)
data class WorkerSettlementsEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "worker_id")
    val worker_id: Long,
    @ColumnInfo(name = "settlement_date", defaultValue = "(date('now','localtime'))")
    val settlement_date: String,
    @ColumnInfo(name = "total_wages")
    val total_wages: Long,
    @ColumnInfo(name = "total_applied")
    val total_applied: Long,
    @ColumnInfo(name = "balance_after")
    val balance_after: Long,
    @ColumnInfo(name = "status", defaultValue = "'applied'")
    val status: String,
    @ColumnInfo(name = "note")
    val note: String? = null,
    @ColumnInfo(name = "created_by")
    val created_by: Long,
    @ColumnInfo(name = "created_at", defaultValue = "(datetime('now','localtime'))")
    val created_at: String,
    @ColumnInfo(name = "approved_by")
    val approved_by: Long? = null,
    @ColumnInfo(name = "updated_at")
    val updated_at: String? = null,
    @ColumnInfo(name = "source_type", defaultValue = "'manual'")
    val source_type: String,
    @ColumnInfo(name = "source_id")
    val source_id: Long? = null,
    @ColumnInfo(name = "line_no", defaultValue = "0")
    val line_no: Long,
    @ColumnInfo(name = "request_id")
    val request_id: String? = null,
)
