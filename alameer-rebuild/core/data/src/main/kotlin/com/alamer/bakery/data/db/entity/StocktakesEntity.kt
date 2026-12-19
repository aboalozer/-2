package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `stocktakes` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "stocktakes",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["created_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["approved_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = BranchesEntity::class, parentColumns = ["id"], childColumns = ["branch_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["created_by"], unique = false, name = "ix_stocktakes_created_by"),
        Index(value = ["approved_by"], unique = false, name = "ix_stocktakes_approved_by"),
        Index(value = ["branch_id"], unique = false, name = "ix_stocktakes_branch_id"),
    ],
)
data class StocktakesEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "location_type")
    val location_type: String,
    @ColumnInfo(name = "branch_id")
    val branch_id: Long? = null,
    @ColumnInfo(name = "stocktake_date", defaultValue = "(date('now','localtime'))")
    val stocktake_date: String,
    @ColumnInfo(name = "status", defaultValue = "'draft'")
    val status: String,
    @ColumnInfo(name = "approved_by")
    val approved_by: Long? = null,
    @ColumnInfo(name = "approved_at")
    val approved_at: String? = null,
    @ColumnInfo(name = "created_by")
    val created_by: Long,
    @ColumnInfo(name = "created_at", defaultValue = "(datetime('now','localtime'))")
    val created_at: String,
    @ColumnInfo(name = "updated_at")
    val updated_at: String? = null,
    @ColumnInfo(name = "request_id")
    val request_id: String? = null,
)
