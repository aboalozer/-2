package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `audit_events` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "audit_events",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["user_id"], onDelete = ForeignKey.SET_NULL, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["event_time"], unique = false, name = "ix_audit_time"),
        Index(value = ["table_name", "record_id"], unique = false, name = "ix_audit_table"),
        Index(value = ["user_id"], unique = false, name = "ix_audit_events_user_id"),
    ],
)
data class AuditEventsEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "event_time", defaultValue = "(datetime('now','localtime'))")
    val event_time: String,
    @ColumnInfo(name = "user_id")
    val user_id: Long? = null,
    @ColumnInfo(name = "action")
    val action: String,
    @ColumnInfo(name = "table_name")
    val table_name: String,
    @ColumnInfo(name = "record_id")
    val record_id: Long? = null,
    @ColumnInfo(name = "before_json")
    val before_json: String? = null,
    @ColumnInfo(name = "after_json")
    val after_json: String? = null,
)