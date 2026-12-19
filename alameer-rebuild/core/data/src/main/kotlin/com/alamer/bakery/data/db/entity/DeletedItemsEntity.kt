package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `deleted_items` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "deleted_items",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["deleted_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["deleted_by"], unique = false, name = "ix_deleted_items_deleted_by"),
    ],
)
data class DeletedItemsEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "table_name")
    val table_name: String,
    @ColumnInfo(name = "record_id")
    val record_id: Long,
    @ColumnInfo(name = "payload_json")
    val payload_json: String,
    @ColumnInfo(name = "deleted_by")
    val deleted_by: Long? = null,
    @ColumnInfo(name = "deleted_at", defaultValue = "(datetime('now','localtime'))")
    val deleted_at: String,
    @ColumnInfo(name = "restored_at")
    val restored_at: String? = null,
)