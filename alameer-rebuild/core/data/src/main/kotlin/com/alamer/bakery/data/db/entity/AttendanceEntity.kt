package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * كيان الجدول `attendance` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "attendance",
    foreignKeys = [
        ForeignKey(entity = UsersEntity::class, parentColumns = ["id"], childColumns = ["created_by"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
        ForeignKey(entity = WorkersEntity::class, parentColumns = ["id"], childColumns = ["worker_id"], onDelete = ForeignKey.NO_ACTION, onUpdate = ForeignKey.NO_ACTION),
    ],
    indices = [
        Index(value = ["created_by"], unique = false, name = "ix_attendance_created_by"),
        Index(value = ["worker_id"], unique = false, name = "ix_attendance_worker_id"),
    ],
)
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "worker_id")
    val worker_id: Long,
    @ColumnInfo(name = "work_date", defaultValue = "(date('now','localtime'))")
    val work_date: String,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "created_by")
    val created_by: Long,
    @ColumnInfo(name = "created_at", defaultValue = "(datetime('now','localtime'))")
    val created_at: String,
    @ColumnInfo(name = "changed_by")
    val changed_by: Long? = null,
    @ColumnInfo(name = "changed_at")
    val changed_at: String? = null,
)