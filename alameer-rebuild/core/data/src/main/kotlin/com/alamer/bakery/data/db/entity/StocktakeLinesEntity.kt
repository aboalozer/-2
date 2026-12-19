package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `stocktake_lines` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "stocktake_lines",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["created_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = ProductsEntity::class, parentColumns = ["id"], childColumns = ["product_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = StocktakesEntity::class, parentColumns = ["id"], childColumns = ["stocktake_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["stocktake_id"], unique = false, name = "ix_stocktake_lines"),
        Index(value = ["created_by"], unique = false, name = "ix_stocktake_lines_created_by"),
        Index(value = ["product_id"], unique = false, name = "ix_stocktake_lines_product_id"),
    ],
)
data class StocktakeLinesEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "stocktake_id")
    val stocktake_id: Long,
    @ColumnInfo(name = "product_id")
    val product_id: Long,
    @ColumnInfo(name = "computed_qty")
    val computed_qty: Long,
    @ColumnInfo(name = "actual_qty")
    val actual_qty: Long,
    @ColumnInfo(name = "diff")
    val diff: Long,
    @ColumnInfo(name = "note")
    val note: String? = null,
    @ColumnInfo(name = "created_by")
    val created_by: Long? = null,
    @ColumnInfo(name = "updated_at")
    val updated_at: String? = null,
    @ColumnInfo(name = "created_at", defaultValue = "(datetime('now','localtime'))")
    val created_at: String,
)