package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `waste` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "waste",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["created_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = ReturnsEntity::class, parentColumns = ["id"], childColumns = ["return_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = BranchesEntity::class, parentColumns = ["id"], childColumns = ["branch_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = ProductsEntity::class, parentColumns = ["id"], childColumns = ["product_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["source_type", "source_id", "line_no"], unique = true, name = "ux_waste_source"),
        Index(value = ["product_id", "waste_date"], unique = false, name = "ix_waste_product"),
        Index(value = ["return_id"], unique = true, name = "ux_waste_return"),
        Index(value = ["created_by"], unique = false, name = "ix_waste_created_by"),
        Index(value = ["branch_id"], unique = false, name = "ix_waste_branch_id"),
        Index(value = ["product_id"], unique = false, name = "ix_waste_product_id"),
    ],
)
data class WasteEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "product_id")
    val product_id: Long,
    @ColumnInfo(name = "location_type")
    val location_type: String,
    @ColumnInfo(name = "branch_id")
    val branch_id: Long? = null,
    @ColumnInfo(name = "qty")
    val qty: Long,
    @ColumnInfo(name = "waste_source")
    val waste_source: String,
    @ColumnInfo(name = "return_id")
    val return_id: Long? = null,
    @ColumnInfo(name = "waste_date", defaultValue = "(date('now','localtime'))")
    val waste_date: String,
    @ColumnInfo(name = "note")
    val note: String? = null,
    @ColumnInfo(name = "created_by")
    val created_by: Long,
    @ColumnInfo(name = "created_at", defaultValue = "(datetime('now','localtime'))")
    val created_at: String,
    @ColumnInfo(name = "status", defaultValue = "'active'")
    val status: String,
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
