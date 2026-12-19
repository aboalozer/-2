package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `other_income` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "other_income",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["created_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["source_type", "source_id", "line_no"], unique = true, name = "ux_other_income_source"),
        Index(value = ["created_by"], unique = false, name = "ix_other_income_created_by"),
    ],
)
data class OtherIncomeEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "income_date", defaultValue = "(date('now','localtime'))")
    val income_date: String,
    @ColumnInfo(name = "amount")
    val amount: Long,
    @ColumnInfo(name = "description")
    val description: String,
    @ColumnInfo(name = "entity_name")
    val entity_name: String? = null,
    @ColumnInfo(name = "status", defaultValue = "'active'")
    val status: String,
    @ColumnInfo(name = "created_by")
    val created_by: Long,
    @ColumnInfo(name = "created_at", defaultValue = "(datetime('now','localtime'))")
    val created_at: String,
    @ColumnInfo(name = "voided_at")
    val voided_at: String? = null,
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
