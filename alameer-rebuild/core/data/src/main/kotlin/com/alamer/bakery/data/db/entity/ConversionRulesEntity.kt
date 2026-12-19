package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `conversion_rules` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "conversion_rules",
    foreignKeys = [
        ForeignKey(entity = UnitsEntity::class, parentColumns = ["id"], childColumns = ["to_unit_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = UnitsEntity::class, parentColumns = ["id"], childColumns = ["from_unit_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = ProductsEntity::class, parentColumns = ["id"], childColumns = ["product_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["to_unit_id"], unique = false, name = "ix_conversion_rules_to_unit_id"),
        Index(value = ["from_unit_id"], unique = false, name = "ix_conversion_rules_from_unit_id"),
        Index(value = ["product_id"], unique = false, name = "ix_conversion_rules_product_id"),
    ],
)
data class ConversionRulesEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "product_id")
    val product_id: Long? = null,
    @ColumnInfo(name = "from_unit_id")
    val from_unit_id: Long,
    @ColumnInfo(name = "to_unit_id")
    val to_unit_id: Long,
    @ColumnInfo(name = "factor_num")
    val factor_num: Long,
    @ColumnInfo(name = "factor_den")
    val factor_den: Long,
    @ColumnInfo(name = "is_active", defaultValue = "1")
    val is_active: Long,
    @ColumnInfo(name = "created_at", defaultValue = "(datetime('now','localtime'))")
    val created_at: String,
    @ColumnInfo(name = "updated_at")
    val updated_at: String? = null,
)