package com.alamer.bakery.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * كيان الجدول `users` — مطابق حرفياً للمخطط المرجعي
 * (قاعدة بيانات العامر المعدله.db). لا يُحذف أي حقل.
 * DDL الفعلي يُستنسخ من [ReferenceSchemaSql] داخل onCreate.
 */
@Entity(
    tableName = "users",
)
data class UsersEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "username")
    val username: String,
    @ColumnInfo(name = "password_hash")
    val password_hash: String? = null,
    @ColumnInfo(name = "password_salt")
    val password_salt: String? = null,
    @ColumnInfo(name = "pin_hash")
    val pin_hash: String? = null,
    @ColumnInfo(name = "pin_salt")
    val pin_salt: String? = null,
    @ColumnInfo(name = "is_owner", defaultValue = "0")
    val is_owner: Long,
    @ColumnInfo(name = "is_active", defaultValue = "1")
    val is_active: Long,
    @ColumnInfo(name = "created_at", defaultValue = "(datetime('now','localtime'))")
    val created_at: String,
    @ColumnInfo(name = "updated_at")
    val updated_at: String? = null,
)