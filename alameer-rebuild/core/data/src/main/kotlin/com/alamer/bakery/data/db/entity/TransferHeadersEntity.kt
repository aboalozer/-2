package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `transfer_headers` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "transfer_headers",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["created_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = BranchesEntity::class, parentColumns = ["id"], childColumns = ["branch_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["created_by"], unique = false, name = "ix_transfer_headers_created_by"),
        Index(value = ["branch_id"], unique = false, name = "ix_transfer_headers_branch_id"),
    ],
)
data class TransferHeadersEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "transfer_no")
    val transfer_no: String? = null,
    @ColumnInfo(name = "from_location_type", defaultValue = "'main'")
    val from_location_type: String,
    @ColumnInfo(name = "branch_id")
    val branch_id: Long,
    @ColumnInfo(name = "transfer_date", defaultValue = "(date('now','localtime'))")
    val transfer_date: String,
    @ColumnInfo(name = "status", defaultValue = "'draft'")
    val status: String,
    @ColumnInfo(name = "note")
    val note: String? = null,
    @ColumnInfo(name = "created_by")
    val created_by: Long,
    @ColumnInfo(name = "created_at", defaultValue = "(datetime('now','localtime'))")
    val created_at: String,
    @ColumnInfo(name = "completed_at")
    val completed_at: String? = null,
    @ColumnInfo(name = "updated_at")
    val updated_at: String? = null,
    @ColumnInfo(name = "request_id")
    val request_id: String? = null,
)
