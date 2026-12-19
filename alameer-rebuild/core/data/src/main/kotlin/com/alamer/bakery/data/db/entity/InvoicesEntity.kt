package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `invoices` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "invoices",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["created_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = CustomersEntity::class, parentColumns = ["id"], childColumns = ["customer_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["created_by"], unique = false, name = "ix_invoices_created_by"),
        Index(value = ["customer_id"], unique = false, name = "ix_invoices_customer_id"),
    ],
)
data class InvoicesEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "invoice_no")
    val invoice_no: String,
    @ColumnInfo(name = "invoice_type")
    val invoice_type: String,
    @ColumnInfo(name = "payment_method")
    val payment_method: String,
    @ColumnInfo(name = "customer_id")
    val customer_id: Long,
    @ColumnInfo(name = "invoice_date", defaultValue = "(date('now','localtime'))")
    val invoice_date: String,
    @ColumnInfo(name = "total")
    val total: Long,
    @ColumnInfo(name = "paid", defaultValue = "0")
    val paid: Long,
    @ColumnInfo(name = "credit_used", defaultValue = "0")
    val credit_used: Long,
    @ColumnInfo(name = "debt_added", defaultValue = "0")
    val debt_added: Long,
    @ColumnInfo(name = "status", defaultValue = "'active'")
    val status: String,
    @ColumnInfo(name = "edit_open", defaultValue = "0")
    val edit_open: Long,
    @ColumnInfo(name = "voided_at")
    val voided_at: String? = null,
    @ColumnInfo(name = "void_reason")
    val void_reason: String? = null,
    @ColumnInfo(name = "created_by")
    val created_by: Long,
    @ColumnInfo(name = "created_at", defaultValue = "(datetime('now','localtime'))")
    val created_at: String,
    @ColumnInfo(name = "updated_at")
    val updated_at: String? = null,
    @ColumnInfo(name = "request_id")
    val request_id: String? = null,
)
