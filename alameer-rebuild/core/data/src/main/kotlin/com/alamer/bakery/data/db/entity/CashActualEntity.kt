package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `cash_actual` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "cash_actual",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["entered_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = BranchesEntity::class, parentColumns = ["id"], childColumns = ["branch_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["entry_date"], unique = false, name = "ix_cash_actual_date"),
        Index(value = ["entered_by"], unique = false, name = "ix_cash_actual_entered_by"),
        Index(value = ["branch_id"], unique = false, name = "ix_cash_actual_branch_id"),
    ],
)
data class CashActualEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "entry_date", defaultValue = "(date('now','localtime'))")
    val entry_date: String,
    @ColumnInfo(name = "location_type")
    val location_type: String,
    @ColumnInfo(name = "branch_id")
    val branch_id: Long? = null,
    @ColumnInfo(name = "amount")
    val amount: Long? = null,
    @ColumnInfo(name = "note")
    val note: String? = null,
    @ColumnInfo(name = "entered_by")
    val entered_by: Long? = null,
    @ColumnInfo(name = "created_at", defaultValue = "(datetime('now','localtime'))")
    val created_at: String,
    @ColumnInfo(name = "updated_at")
    val updated_at: String? = null,
    @ColumnInfo(name = "request_id")
    val request_id: String? = null,
)
