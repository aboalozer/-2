package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `invoice_lines` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "invoice_lines",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["created_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = ProductsEntity::class, parentColumns = ["id"], childColumns = ["product_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = InvoicesEntity::class, parentColumns = ["id"], childColumns = ["invoice_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["invoice_id"], unique = false, name = "ix_invoice_lines"),
        Index(value = ["created_by"], unique = false, name = "ix_invoice_lines_created_by"),
        Index(value = ["product_id"], unique = false, name = "ix_invoice_lines_product_id"),
    ],
)
data class InvoiceLinesEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "invoice_id")
    val invoice_id: Long,
    @ColumnInfo(name = "line_no")
    val line_no: Long,
    @ColumnInfo(name = "product_id")
    val product_id: Long,
    @ColumnInfo(name = "qty")
    val qty: Long,
    @ColumnInfo(name = "unit_price")
    val unit_price: Long,
    @ColumnInfo(name = "line_total")
    val line_total: Long,
    @ColumnInfo(name = "created_at", defaultValue = "(datetime('now','localtime'))")
    val created_at: String,
    @ColumnInfo(name = "created_by")
    val created_by: Long? = null,
    @ColumnInfo(name = "updated_at")
    val updated_at: String? = null,
)