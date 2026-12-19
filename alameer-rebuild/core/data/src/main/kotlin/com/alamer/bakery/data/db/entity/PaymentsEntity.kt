package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `payments` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["created_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = InvoicesEntity::class, parentColumns = ["id"], childColumns = ["invoice_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = CustomersEntity::class, parentColumns = ["id"], childColumns = ["customer_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["source_type", "source_id", "line_no"], unique = true, name = "ux_payments_source"),
        Index(value = ["customer_id", "pay_date"], unique = false, name = "ix_payments_cust"),
        Index(value = ["created_by"], unique = false, name = "ix_payments_created_by"),
        Index(value = ["invoice_id"], unique = false, name = "ix_payments_invoice_id"),
        Index(value = ["customer_id"], unique = false, name = "ix_payments_customer_id"),
    ],
)
data class PaymentsEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "receipt_no")
    val receipt_no: String? = null,
    @ColumnInfo(name = "customer_id")
    val customer_id: Long,
    @ColumnInfo(name = "invoice_id")
    val invoice_id: Long? = null,
    @ColumnInfo(name = "amount")
    val amount: Long,
    @ColumnInfo(name = "pay_date", defaultValue = "(date('now','localtime'))")
    val pay_date: String,
    @ColumnInfo(name = "note")
    val note: String? = null,
    @ColumnInfo(name = "created_by")
    val created_by: Long,
    @ColumnInfo(name = "created_at", defaultValue = "(datetime('now','localtime'))")
    val created_at: String,
    @ColumnInfo(name = "updated_at")
    val updated_at: String? = null,
    @ColumnInfo(name = "status", defaultValue = "'active'")
    val status: String,
    @ColumnInfo(name = "source_type", defaultValue = "'manual'")
    val source_type: String,
    @ColumnInfo(name = "source_id")
    val source_id: Long? = null,
    @ColumnInfo(name = "line_no", defaultValue = "0")
    val line_no: Long,
    @ColumnInfo(name = "request_id")
    val request_id: String? = null,
)
