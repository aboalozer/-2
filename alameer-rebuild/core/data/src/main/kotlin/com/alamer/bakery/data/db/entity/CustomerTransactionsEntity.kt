package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `customer_transactions` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "customer_transactions",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["created_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = ReturnsEntity::class, parentColumns = ["id"], childColumns = ["return_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = PaymentsEntity::class, parentColumns = ["id"], childColumns = ["payment_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = InvoicesEntity::class, parentColumns = ["id"], childColumns = ["invoice_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = CustomersEntity::class, parentColumns = ["id"], childColumns = ["customer_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["customer_id", "tx_date"], unique = false, name = "ix_cust_tx"),
        Index(value = ["created_by"], unique = false, name = "ix_customer_transactions_created_by"),
        Index(value = ["return_id"], unique = false, name = "ix_customer_transactions_return_id"),
        Index(value = ["payment_id"], unique = false, name = "ix_customer_transactions_payment_id"),
        Index(value = ["invoice_id"], unique = false, name = "ix_customer_transactions_invoice_id"),
        Index(value = ["customer_id"], unique = false, name = "ix_customer_transactions_customer_id"),
    ],
)
data class CustomerTransactionsEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "customer_id")
    val customer_id: Long,
    @ColumnInfo(name = "tx_date", defaultValue = "(date('now','localtime'))")
    val tx_date: String,
    @ColumnInfo(name = "tx_type")
    val tx_type: String,
    @ColumnInfo(name = "direction")
    val direction: String,
    @ColumnInfo(name = "amount")
    val amount: Long,
    @ColumnInfo(name = "invoice_id")
    val invoice_id: Long? = null,
    @ColumnInfo(name = "payment_id")
    val payment_id: Long? = null,
    @ColumnInfo(name = "return_id")
    val return_id: Long? = null,
    @ColumnInfo(name = "source_type")
    val source_type: String,
    @ColumnInfo(name = "source_id")
    val source_id: Long,
    @ColumnInfo(name = "line_no", defaultValue = "0")
    val line_no: Long,
    @ColumnInfo(name = "note")
    val note: String? = null,
    @ColumnInfo(name = "created_by")
    val created_by: Long? = null,
    @ColumnInfo(name = "created_at", defaultValue = "(datetime('now','localtime'))")
    val created_at: String,
    @ColumnInfo(name = "status", defaultValue = "'active'")
    val status: String,
    @ColumnInfo(name = "updated_at")
    val updated_at: String? = null,
    @ColumnInfo(name = "request_id")
    val request_id: String? = null,
)
