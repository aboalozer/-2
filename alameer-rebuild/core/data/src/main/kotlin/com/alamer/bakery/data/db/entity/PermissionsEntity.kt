package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `permissions` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "permissions",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["granted_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["user_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["granted_by"], unique = false, name = "ix_permissions_granted_by"),
        Index(value = ["user_id"], unique = false, name = "ix_permissions_user_id"),
    ],
)
data class PermissionsEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "user_id")
    val user_id: Long,
    @ColumnInfo(name = "permission_code")
    val permission_code: String,
    @ColumnInfo(name = "granted", defaultValue = "0")
    val granted: Long,
    @ColumnInfo(name = "granted_by")
    val granted_by: Long? = null,
    @ColumnInfo(name = "granted_at", defaultValue = "(datetime('now','localtime'))")
    val granted_at: String,
)