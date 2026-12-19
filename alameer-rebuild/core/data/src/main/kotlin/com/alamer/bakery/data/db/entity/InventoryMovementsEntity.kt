package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `inventory_movements` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "inventory_movements",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["created_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = BranchesEntity::class, parentColumns = ["id"], childColumns = ["branch_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = ProductsEntity::class, parentColumns = ["id"], childColumns = ["product_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["movement_date"], unique = false, name = "ix_inv_mov_date"),
        Index(value = ["location_type", "branch_id", "product_id"], unique = false, name = "ix_inv_mov_loc"),
        Index(value = ["created_by"], unique = false, name = "ix_inventory_movements_created_by"),
        Index(value = ["branch_id"], unique = false, name = "ix_inventory_movements_branch_id"),
        Index(value = ["product_id"], unique = false, name = "ix_inventory_movements_product_id"),
    ],
)
data class InventoryMovementsEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "product_id")
    val product_id: Long,
    @ColumnInfo(name = "location_type")
    val location_type: String,
    @ColumnInfo(name = "branch_id")
    val branch_id: Long? = null,
    @ColumnInfo(name = "movement_type")
    val movement_type: String,
    @ColumnInfo(name = "qty")
    val qty: Long,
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
    @ColumnInfo(name = "movement_date", defaultValue = "(date('now','localtime'))")
    val movement_date: String,
    @ColumnInfo(name = "status", defaultValue = "'active'")
    val status: String,
    @ColumnInfo(name = "updated_at")
    val updated_at: String? = null,
    @ColumnInfo(name = "request_id")
    val request_id: String? = null,
)
