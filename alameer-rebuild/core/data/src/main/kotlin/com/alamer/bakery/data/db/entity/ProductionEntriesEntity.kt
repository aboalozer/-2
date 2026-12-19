package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `production_entries` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "production_entries",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["created_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = ConversionRulesEntity::class, parentColumns = ["id"], childColumns = ["conversion_rule_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = UnitsEntity::class, parentColumns = ["id"], childColumns = ["unit_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = ProductsEntity::class, parentColumns = ["id"], childColumns = ["product_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = WorkersEntity::class, parentColumns = ["id"], childColumns = ["worker_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["source_type", "source_id", "line_no"], unique = true, name = "ux_production_entries_source"),
        Index(value = ["product_id", "entry_date"], unique = false, name = "ix_prod_product"),
        Index(value = ["worker_id", "entry_date"], unique = false, name = "ix_prod_worker"),
        Index(value = ["created_by"], unique = false, name = "ix_production_entries_created_by"),
        Index(value = ["conversion_rule_id"], unique = false, name = "ix_production_entries_conversion_rule_id"),
        Index(value = ["unit_id"], unique = false, name = "ix_production_entries_unit_id"),
        Index(value = ["product_id"], unique = false, name = "ix_production_entries_product_id"),
        Index(value = ["worker_id"], unique = false, name = "ix_production_entries_worker_id"),
    ],
)
data class ProductionEntriesEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "worker_id")
    val worker_id: Long,
    @ColumnInfo(name = "product_id")
    val product_id: Long,
    @ColumnInfo(name = "entry_date", defaultValue = "(date('now','localtime'))")
    val entry_date: String,
    @ColumnInfo(name = "qty")
    val qty: Long,
    @ColumnInfo(name = "unit_id")
    val unit_id: Long,
    @ColumnInfo(name = "conversion_rule_id")
    val conversion_rule_id: Long? = null,
    @ColumnInfo(name = "factor_num")
    val factor_num: Long? = null,
    @ColumnInfo(name = "factor_den")
    val factor_den: Long? = null,
    @ColumnInfo(name = "result_qty")
    val result_qty: Long,
    @ColumnInfo(name = "flour_bags", defaultValue = "0")
    val flour_bags: Long,
    @ColumnInfo(name = "extra_amount", defaultValue = "0")
    val extra_amount: Long,
    @ColumnInfo(name = "packing_amount", defaultValue = "0")
    val packing_amount: Long,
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
