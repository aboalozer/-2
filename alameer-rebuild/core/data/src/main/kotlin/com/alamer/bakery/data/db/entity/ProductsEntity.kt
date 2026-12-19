package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `products` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "products",
    foreignKeys = [
        ForeignKey(entity = UnitsEntity::class, parentColumns = ["id"], childColumns = ["unit_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = CategoriesEntity::class, parentColumns = ["id"], childColumns = ["category_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["unit_id"], unique = false, name = "ix_products_unit_id"),
        Index(value = ["category_id"], unique = false, name = "ix_products_category_id"),
    ],
)
data class ProductsEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "barcode")
    val barcode: String? = null,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "category_id")
    val category_id: Long? = null,
    @ColumnInfo(name = "unit_id")
    val unit_id: Long,
    @ColumnInfo(name = "wholesale_price", defaultValue = "0")
    val wholesale_price: Long,
    @ColumnInfo(name = "retail_price", defaultValue = "0")
    val retail_price: Long,
    @ColumnInfo(name = "last_sale_price")
    val last_sale_price: Long? = null,
    @ColumnInfo(name = "color")
    val color: String? = null,
    @ColumnInfo(name = "is_active", defaultValue = "1")
    val is_active: Long,
    @ColumnInfo(name = "created_at", defaultValue = "(datetime('now','localtime'))")
    val created_at: String,
    @ColumnInfo(name = "updated_at")
    val updated_at: String? = null,
)